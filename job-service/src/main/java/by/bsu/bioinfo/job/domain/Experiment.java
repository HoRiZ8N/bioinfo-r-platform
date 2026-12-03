package by.bsu.bioinfo.job.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "experiments")
public class Experiment {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "task_id", nullable = false)
    private String taskId;

    @Column(nullable = false)
    private String title;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String sweep;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Experiment() {
    }

    public Experiment(UUID userId, String taskId, String title, String sweep) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.taskId = taskId;
        this.title = title;
        this.sweep = sweep;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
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

    public String getTitle() {
        return title;
    }

    public String getSweep() {
        return sweep;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
