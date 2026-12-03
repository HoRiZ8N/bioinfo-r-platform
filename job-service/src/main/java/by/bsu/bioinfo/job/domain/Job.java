package by.bsu.bioinfo.job.domain;

import by.bsu.bioinfo.contracts.JobStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "jobs")
public class Job {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "task_id", nullable = false)
    private String taskId;

    @Column(name = "experiment_id")
    private UUID experimentId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String params;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobStatus status;

    @JdbcTypeCode(SqlTypes.JSON)
    private String result;

    private String error;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "duration_ms")
    private Long durationMs;

    protected Job() {
    }

    public Job(UUID userId, String taskId, UUID experimentId, String params) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.taskId = taskId;
        this.experimentId = experimentId;
        this.params = params;
        this.status = JobStatus.QUEUED;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public void markRunning(Instant at) {
        if (status == JobStatus.QUEUED) {
            status = JobStatus.RUNNING;
            startedAt = at;
        }
    }

    public void markSucceeded(String result, Instant at, Long durationMs) {
        this.status = JobStatus.SUCCEEDED;
        this.result = result;
        this.error = null;
        this.finishedAt = at;
        this.durationMs = durationMs;
    }

    public void markFailed(String error, Instant at, Long durationMs) {
        this.status = JobStatus.FAILED;
        this.error = error;
        this.finishedAt = at;
        this.durationMs = durationMs;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getTaskId() {
        return taskId;
    }

    public UUID getExperimentId() {
        return experimentId;
    }

    public String getParams() {
        return params;
    }

    public JobStatus getStatus() {
        return status;
    }

    public String getResult() {
        return result;
    }

    public String getError() {
        return error;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public Long getDurationMs() {
        return durationMs;
    }
}
