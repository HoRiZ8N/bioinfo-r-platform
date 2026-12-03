package by.bsu.bioinfo.file.service;

import by.bsu.bioinfo.contracts.DatasetKind;
import by.bsu.bioinfo.contracts.DatasetRef;
import by.bsu.bioinfo.file.domain.Dataset;
import by.bsu.bioinfo.file.domain.FastaSequence;
import by.bsu.bioinfo.file.repository.DatasetRepository;
import by.bsu.bioinfo.file.repository.FastaSequenceRepository;
import by.bsu.bioinfo.file.storage.ObjectStorage;
import by.bsu.bioinfo.file.web.ApiException;
import by.bsu.bioinfo.file.web.dto.DatasetResponse;
import by.bsu.bioinfo.file.web.dto.SequenceResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class DatasetService {

    private static final int SUGGEST_LIMIT = 50;

    private final DatasetRepository datasets;
    private final FastaSequenceRepository sequences;
    private final ObjectStorage storage;

    public DatasetService(DatasetRepository datasets, FastaSequenceRepository sequences, ObjectStorage storage) {
        this.datasets = datasets;
        this.sequences = sequences;
        this.storage = storage;
    }

    @Transactional
    public DatasetResponse register(UUID ownerId, String originalName, DatasetKind requestedKind, Path file) {
        String name = sanitizeName(originalName);
        DatasetKind kind = requestedKind != null ? requestedKind : detectKind(name);
        try {
            Dataset dataset = new Dataset(ownerId, name, kind, Files.size(file), sha256(file));
            List<FastaIndexer.Entry> entries = kind == DatasetKind.FASTA ? FastaIndexer.index(file) : List.of();
            if (kind == DatasetKind.FASTA && entries.isEmpty()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Файл не похож на FASTA: не найдено ни одного заголовка '>'");
            }
            if (kind == DatasetKind.FASTA) {
                dataset.setSequenceCount(entries.size());
            }
            datasets.saveAndFlush(dataset);
            sequences.saveAll(entries.stream()
                    .map(e -> new FastaSequence(dataset.getId(), e.id(), e.description(), e.length()))
                    .toList());
            storage.upload(dataset.getObjectKey(), file);
            return DatasetResponse.of(dataset);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Transactional(readOnly = true)
    public List<DatasetResponse> list(UUID userId, DatasetKind kind) {
        return datasets.findAccessible(userId, kind).stream().map(DatasetResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public Dataset get(UUID userId, UUID datasetId) {
        Dataset dataset = datasets.findById(datasetId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Набор данных не найден"));
        if (!dataset.isAccessibleBy(userId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Набор данных не найден");
        }
        return dataset;
    }

    @Transactional(readOnly = true)
    public DatasetRef resolve(UUID userId, UUID datasetId) {
        Dataset dataset = get(userId, datasetId);
        return new DatasetRef(dataset.getId(), dataset.getName(), dataset.getKind(), dataset.getObjectKey(), dataset.getSha256());
    }

    @Transactional(readOnly = true)
    public List<SequenceResponse> searchSequences(UUID userId, UUID datasetId, String query) {
        Dataset dataset = get(userId, datasetId);
        if (dataset.getKind() != DatasetKind.FASTA) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Набор данных не является FASTA-файлом");
        }
        return sequences.search(dataset.getId(), query == null ? "" : query.trim(), PageRequest.of(0, SUGGEST_LIMIT)).stream()
                .map(s -> new SequenceResponse(s.getSeqId(), s.getDescription(), s.getLength()))
                .toList();
    }

    public InputStream open(Dataset dataset) {
        return storage.open(dataset.getObjectKey());
    }

    @Transactional
    public void delete(UUID userId, UUID datasetId) {
        Dataset dataset = get(userId, datasetId);
        if (dataset.isSystem()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Системные наборы данных удалять нельзя");
        }
        sequences.deleteByDatasetId(dataset.getId());
        datasets.delete(dataset);
        storage.remove(dataset.getObjectKey());
    }

    public static DatasetKind detectKind(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".zip")) {
            return DatasetKind.ARCHIVE;
        }
        if (lower.matches(".*\\.(fasta|fa|fna|ffn|fas)$")) {
            return DatasetKind.FASTA;
        }
        return DatasetKind.TEXT;
    }

    private static String sanitizeName(String name) {
        String base = name == null || name.isBlank() ? "dataset" : Path.of(name).getFileName().toString();
        return base.replaceAll("[^\\p{L}\\p{N}._ -]", "_");
    }

    private static String sha256(Path file) throws IOException {
        try (DigestInputStream in = new DigestInputStream(Files.newInputStream(file), MessageDigest.getInstance("SHA-256"))) {
            in.transferTo(OutputStream.nullOutputStream());
            return HexFormat.of().formatHex(in.getMessageDigest().digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
