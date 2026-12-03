package by.bsu.bioinfo.file.domain;

import by.bsu.bioinfo.contracts.DatasetKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "datasets")
public class Dataset {

    @Id
    private UUID id;

    @Column(name = "owner_id")
    private UUID ownerId;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DatasetKind kind;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(nullable = false)
    private String sha256;

    @Column(name = "object_key", nullable = false)
    private String objectKey;

    @Column(name = "sequence_count")
    private Integer sequenceCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Dataset() {
    }

    public Dataset(UUID ownerId, String name, DatasetKind kind, long sizeBytes, String sha256) {
        this.id = UUID.randomUUID();
        this.ownerId = ownerId;
        this.name = name;
        this.kind = kind;
        this.sizeBytes = sizeBytes;
        this.sha256 = sha256;
        this.objectKey = "datasets/" + id + "/" + name;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public boolean isSystem() {
        return ownerId == null;
    }

    public boolean isAccessibleBy(UUID userId) {
        return isSystem() || ownerId.equals(userId);
    }

    public UUID getId() {
        return id;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getName() {
        return name;
    }

    public DatasetKind getKind() {
        return kind;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getSha256() {
        return sha256;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public Integer getSequenceCount() {
        return sequenceCount;
    }

    public void setSequenceCount(Integer sequenceCount) {
        this.sequenceCount = sequenceCount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
