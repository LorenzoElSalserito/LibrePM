package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.AuditEvent;
import com.lorenzodm.librepm.core.entity.CodeLink;
import com.lorenzodm.librepm.core.entity.CodeRepository;
import com.lorenzodm.librepm.core.entity.Notification;
import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.core.entity.User;
import com.lorenzodm.librepm.repository.CodeLinkRepository;
import com.lorenzodm.librepm.repository.CodeRepositoryRepository;
import com.lorenzodm.librepm.repository.TaskRepository;
import com.lorenzodm.librepm.security.AuthProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Code repositories of a project and what links their commits, branches, pull requests and merge requests to tasks.
 * A pull or merge request reaches LibrePM by signed webhook ({@code CodeWebhookController}) or on request from the
 * provider's API ({@link CodeProviderClient}); both go through {@link #ingest}. Nothing changes a task's status: a
 * merge adds to its activity and proposes the change to the person who carries the task.
 */
@Service
@Transactional
public class CodeRepositoryService {

    private static final Logger log = LoggerFactory.getLogger(CodeRepositoryService.class);

    /** A pull or merge request as both providers describe it. */
    public record ChangeRequest(CodeLink.Kind kind, int number, String title, String body, String branch, String url,
                                CodeLink.State state, String author, Instant updatedAt) {}

    public record ScanResult(int commits, int links) {}

    private static final Pattern GITHUB_PATH = Pattern.compile("[A-Za-z0-9](?:[A-Za-z0-9-]{0,38})/[A-Za-z0-9._-]{1,100}");
    private static final Pattern GITLAB_PATH = Pattern.compile("[A-Za-z0-9_.-]+(?:/[A-Za-z0-9_.-]+){1,10}");
    private static final int SCAN_COMMITS = 500;
    private static final int WEBHOOK_ATTEMPTS = 3;

    private final CodeRepositoryRepository repositories;
    private final CodeLinkRepository links;
    private final TaskRepository tasks;
    private final GitReader git;
    private final CodeProviderClient providers;
    private final SecretStore secrets;
    private final TaskActivityService activity;
    private final NotificationService notifications;
    private final PermissionChecker permissions;
    private final AuthProperties auth;
    private final List<Path> gitRoots;
    private final Set<String> gitlabHosts;
    private final TransactionTemplate transactions;
    private final SecureRandom random = new SecureRandom();

    public CodeRepositoryService(CodeRepositoryRepository repositories, CodeLinkRepository links, TaskRepository tasks,
                                 GitReader git, CodeProviderClient providers, SecretStore secrets, TaskActivityService activity,
                                 NotificationService notifications, PermissionChecker permissions, AuthProperties auth,
                                 PlatformTransactionManager transactionManager, @Value("${LIBREPM_GIT_ROOTS:}") String gitRoots,
                                 @Value("${LIBREPM_GITLAB_HOSTS:}") String gitlabHosts) {
        this.repositories = repositories;
        this.links = links;
        this.tasks = tasks;
        this.git = git;
        this.providers = providers;
        this.secrets = secrets;
        this.activity = activity;
        this.notifications = notifications;
        this.permissions = permissions;
        this.auth = auth;
        this.transactions = new TransactionTemplate(transactionManager);
        this.gitRoots = Arrays.stream(gitRoots.split(",")).map(String::strip).filter(s -> !s.isEmpty())
                .map(s -> Path.of(s).toAbsolutePath().normalize()).toList();
        this.gitlabHosts = new HashSet<>(Set.of("gitlab.com"));
        Arrays.stream(gitlabHosts.split(",")).map(h -> h.strip().toLowerCase(Locale.ROOT)).filter(h -> !h.isEmpty()).forEach(this.gitlabHosts::add);
    }

    // ---------- repositories

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(String projectId) {
        return repositories.findByProjectIdOrderByNameAsc(projectId).stream().map(r -> view(r, null)).toList();
    }

    @Transactional(readOnly = true)
    public CodeRepository get(String projectId, String repositoryId) {
        return repositories.findById(repositoryId).filter(r -> r.getProjectId().equals(projectId))
                .orElseThrow(() -> new ResourceNotFoundException("Repository not found"));
    }

    public Map<String, Object> create(String projectId, Map<String, Object> body) {
        CodeRepository repository = build(projectId, body);
        String secret = apply(repository, body);
        return view(repositories.save(repository), secret);
    }

    /**
     * A repository from a workspace file, checked as when it is added, without token or webhook; null when it does not
     * hold here (a folder of another computer, a folder this server does not allow). Never throws, so a skipped
     * repository does not undo the rest of the import.
     */
    public CodeRepository restore(String projectId, Map<String, Object> body) {
        try {
            return repositories.save(build(projectId, body));
        } catch (RuntimeException e) {
            return null;
        }
    }

    private CodeRepository build(String projectId, Map<String, Object> body) {
        CodeRepository.Kind kind;
        try {
            kind = CodeRepository.Kind.valueOf(String.valueOf(body.get("kind")));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("CODE_KIND_INVALID");
        }
        CodeRepository repository = new CodeRepository(projectId, kind);
        switch (kind) {
            case LOCAL -> repository.setLocalPath(localPath(text(body, "localPath")));
            case GITHUB -> repository.setRemotePath(remotePath(text(body, "remotePath"), GITHUB_PATH));
            case GITLAB -> {
                repository.setRemotePath(remotePath(text(body, "remotePath"), GITLAB_PATH));
                repository.setBaseUrl(CodeProviderClient.baseUrl(text(body, "baseUrl")));
                requireGitlabHost(repository);
            }
        }
        repository.setName(name(text(body, "name"), repository));
        return repository;
    }

    public Map<String, Object> update(String projectId, String repositoryId, Map<String, Object> body) {
        CodeRepository repository = get(projectId, repositoryId);
        if (body.containsKey("name")) repository.setName(name(text(body, "name"), repository));
        String secret = apply(repository, body);
        return view(repositories.save(repository), secret);
    }

    public void delete(String projectId, String repositoryId) {
        CodeRepository repository = get(projectId, repositoryId);
        links.deleteByRepositoryId(repository.getId());
        repositories.delete(repository);
    }

    /** A deleted task, or one moved to another project, keeps no link to the code of its old project. */
    public void taskRemoved(String taskId) {
        links.deleteByTaskId(taskId);
    }

    /** With the project: its repositories and links (MariaDB has no cascade). */
    public void projectRemoved(String projectId) {
        links.deleteByProjectId(projectId);
        repositories.deleteByProjectId(projectId);
    }

    /** Webhook switch, secret regeneration and access token; returns the new webhook secret, shown once, or null. */
    private String apply(CodeRepository repository, Map<String, Object> body) {
        String secret = null;
        if (repository.getKind() != CodeRepository.Kind.LOCAL) {
            if (body.containsKey("accessToken")) {
                String token = text(body, "accessToken");
                repository.setAccessToken(token == null || token.isBlank() ? null : secrets.seal(token.strip()));
            }
            if (body.containsKey("webhookEnabled")) repository.setWebhookEnabled(Boolean.TRUE.equals(body.get("webhookEnabled")));
            boolean regenerate = Boolean.TRUE.equals(body.get("regenerateSecret"));
            if (repository.isWebhookEnabled() && (regenerate || repository.getWebhookSecret() == null)) {
                byte[] bytes = new byte[32];
                random.nextBytes(bytes);
                secret = HexFormat.of().formatHex(bytes);
                repository.setWebhookSecret(secrets.seal(secret));
            }
        }
        return secret;
    }

    private Map<String, Object> view(CodeRepository r, String newSecret) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", r.getId());
        view.put("projectId", r.getProjectId());
        view.put("name", r.getName());
        view.put("kind", r.getKind().name());
        view.put("localPath", r.getLocalPath());
        view.put("remotePath", r.getRemotePath());
        view.put("baseUrl", r.getBaseUrl());
        view.put("webUrl", webUrl(r));
        view.put("webhookEnabled", r.isWebhookEnabled());
        view.put("webhookPath", r.getKind() == CodeRepository.Kind.LOCAL ? null
                : "/api/webhooks/" + r.getKind().name().toLowerCase(Locale.ROOT) + "/" + r.getId());
        view.put("hasToken", r.getAccessToken() != null);
        view.put("available", r.getKind() != CodeRepository.Kind.LOCAL || git.installed() && localAllowed(r.getLocalPath()));
        view.put("lastSyncedAt", r.getLastSyncedAt());
        view.put("links", links.countByRepositoryId(r.getId()));
        if (newSecret != null) view.put("webhookSecret", newSecret);
        return view;
    }

    private static String webUrl(CodeRepository r) {
        return switch (r.getKind()) {
            case LOCAL -> null;
            case GITHUB -> "https://github.com/" + r.getRemotePath();
            case GITLAB -> r.getBaseUrl() + "/" + r.getRemotePath();
        };
    }

    private String localPath(String folder) {
        if (folder == null || folder.isBlank()) throw new BadRequestException("GIT_FOLDER_NOT_FOUND");
        Path path = Path.of(folder.strip()).toAbsolutePath().normalize();
        if (!localAllowed(path.toString())) throw new BadRequestException("GIT_FOLDER_NOT_ALLOWED");
        git.requireRepository(path.toString());
        return path.toString();
    }

    /**
     * A local folder is read on the machine that runs the backend: the person's own computer in the desktop app; on a
     * shared server only under the folders its operator lists in {@code LIBREPM_GIT_ROOTS}.
     */
    boolean localAllowed(String folder) {
        if (folder == null) return false;
        if (!auth.isEnabled()) return true;
        // Real paths on both sides: a link inside an allowed folder must not lead out of it.
        Path path = real(Path.of(folder));
        return gitRoots.stream().map(CodeRepositoryService::real).anyMatch(path::startsWith);
    }

    /**
     * The GitLab instance the server will call: any in the desktop app; on a shared server only gitlab.com and the
     * hosts its operator lists in {@code LIBREPM_GITLAB_HOSTS}, so a project editor cannot make the server call an
     * address of its internal network.
     */
    private void requireGitlabHost(CodeRepository repository) {
        if (!auth.isEnabled()) return;
        String host = URI.create(repository.getBaseUrl()).getHost();
        if (host == null || !gitlabHosts.contains(host.toLowerCase(Locale.ROOT).replaceAll("\\.$", ""))) {
            throw new BadRequestException("CODE_HOST_NOT_ALLOWED");
        }
    }

    private static Path real(Path path) {
        try {
            return path.toRealPath();
        } catch (IOException e) {
            return path.toAbsolutePath().normalize();
        }
    }

    private static String remotePath(String value, Pattern format) {
        String path = value == null ? "" : value.strip().replaceAll("^/+|/+$|\\.git$", "");
        if (!format.matcher(path).matches() || path.length() > 255 || path.contains("..")) throw new BadRequestException("CODE_REMOTE_INVALID");
        return path;
    }

    private static String name(String given, CodeRepository r) {
        String name = given == null || given.isBlank()
                ? (r.getKind() == CodeRepository.Kind.LOCAL ? Path.of(r.getLocalPath()).getFileName().toString() : r.getRemotePath())
                : given.strip();
        return name.length() <= 120 ? name : name.substring(0, 120);
    }

    // ---------- local repositories

    /**
     * Reads the newest commits of every branch and the branch names, and links those that name a task. Git runs
     * outside any transaction (up to its time limit): only the links are written in one, afterwards.
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public ScanResult scan(String projectId, String repositoryId, String actor) {
        CodeRepository found = local(projectId, repositoryId);
        List<GitReader.Commit> commits = git.commits(found.getLocalPath(), null, SCAN_COMMITS);
        List<GitReader.Branch> branches = git.branches(found.getLocalPath());
        int linked = transactions.execute(status -> {
            CodeRepository repository = get(projectId, repositoryId);
            int count = 0;
            for (GitReader.Commit commit : commits) {
                for (Integer number : CodeReferences.numbers(commit.message())) {
                    count += link(repository, number, CodeLink.Kind.COMMIT, commit.hash(), commit.subject(), null, null,
                            commit.author(), commit.date(), actor) ? 1 : 0;
                }
            }
            for (GitReader.Branch branch : branches) {
                Integer number = CodeReferences.branchNumber(branch.name());
                if (number != null) {
                    count += link(repository, number, CodeLink.Kind.BRANCH, branch.name(), branch.name(), null, null, null,
                            branch.date(), actor) ? 1 : 0;
                }
            }
            repository.setLastSyncedAt(Instant.now());
            return count;
        });
        return new ScanResult(commits.size(), linked);
    }

    public CodeRepository local(String projectId, String repositoryId) {
        CodeRepository repository = get(projectId, repositoryId);
        if (repository.getKind() != CodeRepository.Kind.LOCAL) throw new BadRequestException("CODE_KIND_INVALID");
        if (!localAllowed(repository.getLocalPath())) throw new BadRequestException("GIT_FOLDER_NOT_ALLOWED");
        return repository;
    }

    // ---------- pull and merge requests

    /**
     * Asks the provider for the newest pull or merge requests and links them; returns the new links. The provider is
     * asked outside any transaction, so a slow one never holds the database.
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public int refresh(String projectId, String repositoryId, String actor) {
        CodeRepository found = get(projectId, repositoryId);
        if (found.getKind() == CodeRepository.Kind.LOCAL) throw new BadRequestException("CODE_KIND_INVALID");
        if (found.getKind() == CodeRepository.Kind.GITLAB) requireGitlabHost(found);
        List<ChangeRequest> changes = providers.recent(found);
        return transactions.execute(status -> {
            CodeRepository repository = get(projectId, repositoryId);
            int linked = 0;
            for (ChangeRequest change : changes) linked += ingest(repository, change, actor);
            return linked;
        });
    }

    /**
     * The webhook secret of a repository that receives webhooks of that provider, or empty: an unknown repository,
     * another provider, the switch off or a secret the current key cannot open all answer the same, so the address
     * reveals nothing to the caller. The last case is logged: the owner regenerates the secret.
     */
    @Transactional(readOnly = true)
    public Optional<String> webhookSecret(CodeRepository.Kind kind, String repositoryId) {
        return repositories.findById(repositoryId)
                .filter(r -> r.getKind() == kind && r.isWebhookEnabled() && r.getWebhookSecret() != null)
                .map(r -> {
                    String secret = secrets.open(r.getWebhookSecret());
                    if (secret == null) log.warn("Webhook secret of repository {} cannot be opened with the current key: regenerate it", r.getId());
                    return secret;
                });
    }

    /**
     * A webhook event, in a transaction of its own. A repository deleted since the signature was checked is not found
     * (404). The provider may deliver the same event twice at once: the first to save a link wins, and the other,
     * refused by the unique key (or, on SQLite, by the lock the first holds), runs again and finds that link.
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public int ingestWebhook(String repositoryId, ChangeRequest change) {
        for (int attempt = 1; ; attempt++) {
            try {
                return transactions.execute(status -> ingestStored(repositoryId, change));
            } catch (DataIntegrityViolationException | ConcurrencyFailureException e) {
                if (attempt == WEBHOOK_ATTEMPTS) throw e;
                pause(attempt);
            }
        }
    }

    private static void pause(int attempt) {
        try {
            Thread.sleep(50L * attempt);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private int ingestStored(String repositoryId, ChangeRequest change) {
        CodeRepository repository = repositories.findById(repositoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Repository not found"));
        return ingest(repository, change, null);
    }

    /** Links a pull or merge request to the tasks it names (title, description, branch) and follows its state. */
    public int ingest(CodeRepository repository, ChangeRequest change, String actor) {
        Set<Integer> numbers = new LinkedHashSet<>(CodeReferences.numbers(change.title()));
        numbers.addAll(CodeReferences.numbers(change.body()));
        Integer fromBranch = CodeReferences.branchNumber(change.branch());
        if (fromBranch != null) numbers.add(fromBranch);
        int linked = 0;
        for (Integer number : numbers) {
            linked += link(repository, number, change.kind(), String.valueOf(change.number()), change.title(), change.url(),
                    change.state(), change.author(), change.updatedAt(), actor) ? 1 : 0;
        }
        repository.setLastSyncedAt(Instant.now());
        repositories.save(repository);
        return linked;
    }

    /** Records or updates one link; true when it is new. A merge is told to the task once. */
    private boolean link(CodeRepository repository, int number, CodeLink.Kind kind, String externalId, String title,
                         String url, CodeLink.State state, String author, Instant when, String actor) {
        Task task = tasks.findByProjectIdAndReferenceNumber(repository.getProjectId(), number).orElse(null);
        if (task == null) return false;
        Optional<CodeLink> existing = links.findByRepositoryIdAndKindAndExternalIdAndTaskId(repository.getId(), kind, externalId, task.getId());
        CodeLink link = existing.orElseGet(() -> new CodeLink(repository, task.getId(), kind, externalId));
        CodeLink.State before = link.getState();
        // Webhooks may arrive out of order: an older event changes nothing, and a merged request stays merged.
        boolean stale = existing.isPresent() && when != null && link.getOccurredAt() != null && when.isBefore(link.getOccurredAt());
        if (stale || before == CodeLink.State.MERGED && state != CodeLink.State.MERGED) return false;
        link.setTitle(clip(title, 255));
        link.setUrl(url);
        link.setState(state);
        link.setAuthor(clip(author, 120));
        link.setOccurredAt(when != null ? when : Instant.now());
        links.save(link);
        if (existing.isEmpty()) activity.record(task.getId(), actor, AuditEvent.Action.CODE_LINKED, details(repository, link));
        if (state == CodeLink.State.MERGED && before != CodeLink.State.MERGED) merged(repository, task, link, actor);
        return existing.isEmpty();
    }

    /** The merge goes in the activity, and the person who carries the task is asked whether it is done. */
    private void merged(CodeRepository repository, Task task, CodeLink link, String actor) {
        activity.record(task.getId(), actor, AuditEvent.Action.CODE_MERGED, details(repository, link));
        if (task.getStatus() != null && task.getStatus().isCompleted()) return;
        User recipient = task.getAssignedTo() != null ? task.getAssignedTo() : task.getProject().getOwner();
        if (recipient == null || !recipient.isActive() || !permissions.hasPermission(recipient.getId(), task.getProject().getId(), "PROJECT_READ")) return;
        String label = (link.getKind() == CodeLink.Kind.MERGE_REQUEST ? "Merge request !" : "Pull request #") + link.getExternalId();
        notifications.create(recipient, null, Notification.NotificationType.CODE_MERGED,
                label + " merged for \"" + task.getTitle() + "\": is the task done?", "TASK", task.getId(),
                task.getProject().getId(), task.getTitle());
    }

    private static Map<String, Object> details(CodeRepository repository, CodeLink link) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("kind", link.getKind().name());
        details.put("ref", link.getExternalId());
        details.put("title", link.getTitle());
        details.put("repository", repository.getName());
        return details;
    }

    // ---------- tasks

    /** What the task's «Development» section shows: the branch name to use and every link, newest first. */
    @Transactional(readOnly = true)
    public Map<String, Object> forTask(String projectId, String taskId) {
        Task task = tasks.findByIdAndProjectId(taskId, projectId).orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        Map<String, String> names = new HashMap<>();
        repositories.findByProjectIdOrderByNameAsc(projectId).forEach(r -> names.put(r.getId(), r.getName()));
        List<Map<String, Object>> items = links.findByTaskIdOrderByOccurredAtDesc(taskId).stream().map(l -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", l.getId());
            item.put("repositoryId", l.getRepositoryId());
            item.put("repository", names.get(l.getRepositoryId()));
            item.put("kind", l.getKind().name());
            item.put("ref", l.getExternalId());
            item.put("title", l.getTitle());
            item.put("url", l.getUrl());
            item.put("state", l.getState() == null ? null : l.getState().name());
            item.put("author", l.getAuthor());
            item.put("occurredAt", l.getOccurredAt());
            return item;
        }).toList();
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("branchName", task.getReferenceNumber() == null ? null : CodeReferences.branchName(task.getReferenceNumber(), task.getTitle()));
        view.put("links", items);
        return view;
    }

    // ---------- helpers

    static String text(Map<String, Object> body, String key) {
        Object value = body.get(key);
        return value == null ? null : value.toString();
    }

    static String clip(String value, int max) {
        if (value == null) return null;
        String line = value.strip();
        return line.length() <= max ? line : line.substring(0, max - 1) + "…";
    }

    static Instant instant(JsonNode node) {
        if (node == null || node.isNull() || node.asText().isBlank()) return null;
        try {
            return OffsetDateTime.parse(node.asText()).toInstant();
        } catch (RuntimeException e) {
            return null;
        }
    }
}
