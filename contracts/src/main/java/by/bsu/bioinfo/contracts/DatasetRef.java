package by.bsu.bioinfo.contracts;

import java.util.UUID;

public record DatasetRef(UUID id, String name, DatasetKind kind, String objectKey, String sha256) {
}
