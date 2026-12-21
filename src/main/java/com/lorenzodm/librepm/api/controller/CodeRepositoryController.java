package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.CodeRepositoryService;
import com.lorenzodm.librepm.service.GitReader;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Code repositories of a project, their read-only browser (local Git) and the code linked to a task. The project gate
 * ({@code AuthenticatedIdentityConfig}) asks PROJECT_READ to read and PROJECT_WRITE to change; every route names its
 * caller ({@link CurrentUser}), so a request without identity is refused as on the other project routes.
 */
@RestController
@RequestMapping("/api/projects/{projectId}")
public class CodeRepositoryController {

    private final CodeRepositoryService service;
    private final GitReader git;

    public CodeRepositoryController(CodeRepositoryService service, GitReader git) {
        this.service = service;
        this.git = git;
    }

    @GetMapping("/repositories")
    public List<Map<String, Object>> list(@CurrentUser String actor, @PathVariable String projectId) {
        return service.list(projectId);
    }

    @PostMapping("/repositories")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> create(@CurrentUser String actor, @PathVariable String projectId, @RequestBody Map<String, Object> body) {
        return service.create(projectId, body);
    }

    @PatchMapping("/repositories/{repositoryId}")
    public Map<String, Object> update(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String repositoryId,
                                      @RequestBody Map<String, Object> body) {
        return service.update(projectId, repositoryId, body);
    }

    @DeleteMapping("/repositories/{repositoryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String repositoryId) {
        service.delete(projectId, repositoryId);
    }

    @PostMapping("/repositories/{repositoryId}/scan")
    public CodeRepositoryService.ScanResult scan(@CurrentUser String actor, @PathVariable String projectId,
                                                 @PathVariable String repositoryId) {
        return service.scan(projectId, repositoryId, actor);
    }

    @PostMapping("/repositories/{repositoryId}/refresh")
    public Map<String, Object> refresh(@CurrentUser String actor, @PathVariable String projectId,
                                       @PathVariable String repositoryId) {
        return Map.of("links", service.refresh(projectId, repositoryId, actor));
    }

    @GetMapping("/repositories/{repositoryId}/branches")
    public List<GitReader.Branch> branches(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String repositoryId) {
        return git.branches(service.local(projectId, repositoryId).getLocalPath());
    }

    @GetMapping("/repositories/{repositoryId}/commits")
    public List<GitReader.Commit> commits(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String repositoryId,
                                          @RequestParam(required = false) String ref,
                                          @RequestParam(defaultValue = "50") int limit) {
        return git.commits(service.local(projectId, repositoryId).getLocalPath(), ref == null || ref.isBlank() ? "HEAD" : ref,
                Math.min(limit, 200));
    }

    @GetMapping("/repositories/{repositoryId}/tree")
    public List<GitReader.Entry> tree(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String repositoryId,
                                      @RequestParam(required = false) String ref, @RequestParam(required = false) String path) {
        return git.tree(service.local(projectId, repositoryId).getLocalPath(), ref, path);
    }

    @GetMapping("/repositories/{repositoryId}/file")
    public GitReader.FileContent file(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String repositoryId,
                                      @RequestParam(required = false) String ref, @RequestParam String path) {
        return git.file(service.local(projectId, repositoryId).getLocalPath(), ref, path);
    }

    @GetMapping("/tasks/{taskId}/code")
    public Map<String, Object> taskCode(@CurrentUser String actor, @PathVariable String projectId, @PathVariable String taskId) {
        return service.forTask(projectId, taskId);
    }
}
