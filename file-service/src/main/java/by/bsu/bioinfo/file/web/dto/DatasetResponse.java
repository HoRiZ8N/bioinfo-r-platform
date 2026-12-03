package by.bsu.bioinfo.file.web.dto;

import by.bsu.bioinfo.contracts.DatasetKind;
import by.bsu.bioinfo.file.domain.Dataset;

import java.time.Instant;
import java.util.UUID;

public record DatasetResponse(
        UUID id,
        String name,
        DatasetKind kind,
        long sizeBytes,
        Integer sequenceCount,
        boolean system,
        Instant createdAt
) {

    public static DatasetResponse of(Dataset d) {
        return new DatasetResponse(d.getId(), d.getName(), d.getKind(), d.getSizeBytes(), d.getSequenceCount(), d.isSystem(), d.getCreatedAt());
    }
}
