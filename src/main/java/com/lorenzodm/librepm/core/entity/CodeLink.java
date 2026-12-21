package com.lorenzodm.librepm.core.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** A commit, branch, pull request or merge request of a {@link CodeRepository} that names a task of its project. */
@Entity
@Table(name = "code_links")
public class CodeLink {

    public enum Kind { COMMIT, BRANCH, PULL_REQUEST, MERGE_REQUEST }

    public enum State { OPEN, MERGED, CLOSED }

    @Id
    @Column(name = "id", nullable = false, updatable = false, length = 36)
    private String id = UUID.randomUUID().toString();

    @Column(name = "repository_id", nullable = false, updatable = false)
    private String repositoryId;

    @Column(name = "project_id", nullable = false, updatable = false)
    private String projectId;

    @Column(name = "task_id", nullable = false, updatable = false)
    private String taskId;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, updatable = false, length = 20)
    private Kind kind;

    /** The commit hash, the branch name, or the pull/merge request number. */
    @Column(name = "external_id", nullable = false, updatable = false)
    private String externalId;

    @Column(name = "title")
    private String title;

    @Column(name = "url")
    private String url;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", length = 10)
    private State state;

    @Column(name = "author", length = 120)
    private String author;

    @Column(name = "occurred_at")
    private Instant occurredAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected CodeLink() {
    }

    public CodeLink(CodeRepository repository, String taskId, Kind kind, String externalId) {
        this.repositoryId = repository.getId();
        this.projectId = repository.getProjectId();
        this.taskId = taskId;
        this.kind = kind;
        this.externalId = externalId;
    }

    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }

    public String getId() { return id; }
    public String getRepositoryId() { return repositoryId; }
    public String getProjectId() { return projectId; }
    public String getTaskId() { return taskId; }
    public Kind getKind() { return kind; }
    public String getExternalId() { return externalId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public State getState() { return state; }
    public void setState(State state) { this.state = state; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public Instant getOccurredAt() { return occurredAt; }
    public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
