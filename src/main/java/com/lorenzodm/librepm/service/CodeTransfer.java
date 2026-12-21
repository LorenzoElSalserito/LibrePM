package com.lorenzodm.librepm.service;

import static com.lorenzodm.librepm.service.TransferValues.instant;

import com.fasterxml.jackson.databind.JsonNode;
import com.lorenzodm.librepm.core.entity.CodeLink;
import com.lorenzodm.librepm.core.entity.CodeRepository;
import com.lorenzodm.librepm.repository.CodeLinkRepository;
import com.lorenzodm.librepm.repository.CodeRepositoryRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;

/**
 * Code repositories and their links to tasks in the workspace export. Access tokens and webhook secrets never leave
 * the installation: a repository comes back without them and with webhooks off. A repository is checked as when it is
 * added, so a local folder that is not a repository here, or that this server does not allow, is skipped with a
 * warning, and its links with it.
 */
@Component
public class CodeTransfer {

    private final CodeRepositoryRepository repositories;
    private final CodeLinkRepository links;
    private final CodeRepositoryService service;

    public CodeTransfer(CodeRepositoryRepository repositories, CodeLinkRepository links, CodeRepositoryService service) {
        this.repositories = repositories;
        this.links = links;
        this.service = service;
    }

    public List<Map<String, Object>> export(String projectId) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (CodeRepository r : repositories.findByProjectIdOrderByNameAsc(projectId)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", r.getName());
            m.put("kind", r.getKind().name());
            m.put("localPath", r.getLocalPath());
            m.put("remotePath", r.getRemotePath());
            m.put("baseUrl", r.getBaseUrl());
            m.put("links", links.findByRepositoryId(r.getId()).stream().map(l -> {
                Map<String, Object> lm = new LinkedHashMap<>();
                lm.put("taskRef", l.getTaskId());
                lm.put("kind", l.getKind().name());
                lm.put("ref", l.getExternalId());
                lm.put("title", l.getTitle());
                lm.put("url", l.getUrl());
                lm.put("state", l.getState() == null ? null : l.getState().name());
                lm.put("author", l.getAuthor());
                lm.put("occurredAt", l.getOccurredAt() == null ? null : l.getOccurredAt().toString());
                return lm;
            }).toList());
            list.add(m);
        }
        return list;
    }

    public void importInto(String projectId, String projectName, JsonNode list, Map<String, String> taskIds, List<String> warnings) {
        if (list == null || !list.isArray()) return;
        for (JsonNode node : list) {
            Map<String, Object> body = new HashMap<>();
            for (String field : List.of("name", "kind", "localPath", "remotePath", "baseUrl")) body.put(field, text(node, field));
            CodeRepository repository = service.restore(projectId, body);
            if (repository == null) {
                warnings.add("The code repository '" + Objects.toString(body.get("name"), "") + "' of project '" + projectName
                        + "' was skipped: it cannot be linked on this installation");
                continue;
            }
            Set<String> seen = new HashSet<>();
            for (JsonNode ln : iterable(node.get("links"))) {
                String taskId = taskIds.get(text(ln, "taskRef"));
                CodeLink.Kind kind = choice(CodeLink.Kind.class, text(ln, "kind"));
                String ref = text(ln, "ref");
                if (taskId == null || kind == null || ref == null || ref.length() > 191 || !seen.add(kind + "\n" + ref + "\n" + taskId)) continue;
                CodeLink link = new CodeLink(repository, taskId, kind, ref);
                link.setTitle(CodeRepositoryService.clip(text(ln, "title"), 255));
                String url = text(ln, "url");
                link.setUrl(url != null && (url.startsWith("https://") || url.startsWith("http://")) ? url : null);
                link.setState(choice(CodeLink.State.class, text(ln, "state")));
                link.setAuthor(CodeRepositoryService.clip(text(ln, "author"), 120));
                link.setOccurredAt(instant(text(ln, "occurredAt")));
                links.save(link);
            }
        }
    }

    private static Iterable<JsonNode> iterable(JsonNode node) {
        return node == null || !node.isArray() ? List.of() : node;
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node == null ? null : node.get(field);
        return value == null || value.isNull() || !value.isValueNode() ? null : value.asText();
    }

    private static <E extends Enum<E>> E choice(Class<E> type, String value) {
        if (value == null) return null;
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

}
