package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.core.entity.CodeLink;
import com.lorenzodm.librepm.core.entity.CodeRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * GitHub and GitLab as they describe pull and merge requests, in webhooks and in their REST APIs. Requests go only to
 * the provider of the repository ({@code api.github.com}, or the GitLab instance given for it), over HTTPS, with the
 * repository's token when it has one, never following redirects; only when someone asks for an update.
 */
@Service
public class CodeProviderClient {
    private static final int PAGE = 50;
    private static final int MAX_BODY = 4 * 1024 * 1024;

    private final ObjectMapper json;
    private final SecretStore secrets;
    private final String githubApi;
    /** The request timeout covers the headers only: the body too must arrive within this, however slowly it drips. */
    private final Duration bodyTime;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NEVER).build();

    public CodeProviderClient(ObjectMapper json, SecretStore secrets,
                              @Value("${librepm.code.github-api:https://api.github.com}") String githubApi,
                              @Value("${librepm.code.body-timeout-ms:30000}") long bodyTimeoutMs) {
        this.json = json;
        this.bodyTime = Duration.ofMillis(bodyTimeoutMs);
        this.secrets = secrets;
        this.githubApi = githubApi.replaceAll("/+$", "");
    }

    /** A GitLab address: HTTPS only, no credentials, query or fragment. */
    public static String baseUrl(String value) {
        String url = value == null || value.isBlank() ? "https://gitlab.com" : value.strip().replaceAll("/+$", "");
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("CODE_URL_INVALID");
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (uri.getHost() == null || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null
                || !"https".equals(scheme) || url.length() > 255) {
            throw new BadRequestException("CODE_URL_INVALID");
        }
        return url;
    }

    /** The newest pull or merge requests of the repository, open and closed. */
    public List<CodeRepositoryService.ChangeRequest> recent(CodeRepository repository) {
        String token = repository.getAccessToken() == null ? null : secrets.open(repository.getAccessToken());
        if (repository.getAccessToken() != null && token == null) throw new ConflictException("SECRET_STORE_UNAVAILABLE");
        List<CodeRepositoryService.ChangeRequest> changes = new ArrayList<>();
        switch (repository.getKind()) {
            case GITHUB -> {
                JsonNode list = get(githubApi + "/repos/" + repository.getRemotePath() + "/pulls?state=all&sort=updated&direction=desc&per_page=" + PAGE,
                        token == null ? null : "Bearer " + token, "Authorization", "application/vnd.github+json");
                list.forEach(pr -> changes.add(github(pr)));
            }
            case GITLAB -> {
                String project = URLEncoder.encode(repository.getRemotePath(), StandardCharsets.UTF_8);
                JsonNode list = get(repository.getBaseUrl() + "/api/v4/projects/" + project + "/merge_requests?state=all&order_by=updated_at&per_page=" + PAGE,
                        token, "PRIVATE-TOKEN", "application/json");
                list.forEach(mr -> changes.add(gitlab(mr, mr.path("author"), mr.path("web_url"))));
            }
            case LOCAL -> throw new BadRequestException("CODE_KIND_INVALID");
        }
        return changes;
    }

    private JsonNode get(String url, String credential, String header, String accept) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20))
                .header("Accept", accept).header("User-Agent", "LibrePM");
        if (credential != null) request.header(header, credential);
        HttpResponse<InputStream> response;
        byte[] body;
        try {
            response = http.send(request.GET().build(), HttpResponse.BodyHandlers.ofInputStream());
            body = readCapped(response.body());
        } catch (IOException e) {
            throw new ConflictException("CODE_PROVIDER_UNREACHABLE");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ConflictException("CODE_PROVIDER_UNREACHABLE");
        }
        int status = response.statusCode();
        if (status == 401 || status == 403) throw new ConflictException("CODE_PROVIDER_DENIED");
        if (status == 404) throw new ConflictException("CODE_PROVIDER_NOT_FOUND");
        if (status != 200 || body.length > MAX_BODY) throw new ConflictException("CODE_PROVIDER_ERROR");
        try {
            JsonNode node = json.readTree(body);
            if (!node.isArray()) throw new ConflictException("CODE_PROVIDER_ERROR");
            return node;
        } catch (IOException e) {
            throw new ConflictException("CODE_PROVIDER_ERROR");
        }
    }

    /** Never more than the cap, whatever the provider sends, and never longer than {@link #bodyTime}. */
    private byte[] readCapped(InputStream in) throws IOException, InterruptedException {
        try (in) {
            CompletableFuture<byte[]> read = CompletableFuture.supplyAsync(() -> {
                try {
                    return in.readNBytes(MAX_BODY + 1);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
            try {
                return read.get(bodyTime.toMillis(), TimeUnit.MILLISECONDS);
            } catch (TimeoutException e) {
                read.cancel(true);
                throw new IOException("The provider's answer is too slow", e);
            } catch (ExecutionException e) {
                throw new IOException(e.getCause());
            }
        }
    }

    /** A GitHub pull request, from the API or from the {@code pull_request} webhook event. */
    public static CodeRepositoryService.ChangeRequest github(JsonNode pr) {
        boolean merged = pr.path("merged").asBoolean(false) || !pr.path("merged_at").isMissingNode() && !pr.path("merged_at").isNull();
        CodeLink.State state = merged ? CodeLink.State.MERGED : "closed".equals(pr.path("state").asText()) ? CodeLink.State.CLOSED : CodeLink.State.OPEN;
        return new CodeRepositoryService.ChangeRequest(CodeLink.Kind.PULL_REQUEST, pr.path("number").asInt(),
                pr.path("title").asText(null), pr.path("body").asText(null), pr.path("head").path("ref").asText(null),
                https(pr.path("html_url")), state, pr.path("user").path("login").asText(null),
                CodeRepositoryService.instant(pr.path("updated_at")));
    }

    /**
     * A GitLab merge request: from the API (the request itself, its {@code author}, {@code web_url}) or from the
     * {@code Merge Request Hook} ({@code object_attributes}, the event's {@code user}, {@code url}).
     */
    public static CodeRepositoryService.ChangeRequest gitlab(JsonNode mr, JsonNode author, JsonNode url) {
        CodeLink.State state = switch (mr.path("state").asText()) {
            case "merged" -> CodeLink.State.MERGED;
            case "closed", "locked" -> CodeLink.State.CLOSED;
            default -> CodeLink.State.OPEN;
        };
        return new CodeRepositoryService.ChangeRequest(CodeLink.Kind.MERGE_REQUEST, mr.path("iid").asInt(),
                mr.path("title").asText(null), mr.path("description").asText(null), mr.path("source_branch").asText(null),
                https(url), state, author.path("username").asText(null), CodeRepositoryService.instant(mr.path("updated_at")));
    }

    /** A link shown to people: only an http(s) address, never another scheme. */
    private static String https(JsonNode node) {
        String url = node == null || node.isNull() ? null : node.asText(null);
        return url != null && (url.startsWith("https://") || url.startsWith("http://")) && url.length() <= 2000 ? url : null;
    }
}
