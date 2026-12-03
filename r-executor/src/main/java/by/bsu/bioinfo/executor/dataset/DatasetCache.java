package by.bsu.bioinfo.executor.dataset;

import by.bsu.bioinfo.contracts.DatasetKind;
import by.bsu.bioinfo.contracts.DatasetRef;
import by.bsu.bioinfo.executor.config.ExecutorProperties;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Component
public class DatasetCache {

    private static final String EXTRACTED_DIR = "extracted";
    private static final String COMPLETE_MARKER = ".complete";

    private final MinioClient client;
    private final String bucket;
    private final Path root;
    private final Map<String, Object> locks = new ConcurrentHashMap<>();

    public DatasetCache(ExecutorProperties properties) {
        ExecutorProperties.Storage storage = properties.storage();
        this.client = MinioClient.builder()
                .endpoint(storage.endpoint())
                .credentials(storage.accessKey(), storage.secretKey())
                .build();
        this.bucket = storage.bucket();
        this.root = properties.cacheDir();
    }

    public Path materialize(DatasetRef ref) throws IOException {
        synchronized (locks.computeIfAbsent(ref.sha256(), key -> new Object())) {
            Path dir = root.resolve(ref.sha256());
            Path file = dir.resolve(ref.name());
            if (!Files.exists(dir.resolve(COMPLETE_MARKER))) {
                Files.createDirectories(dir);
                download(ref.objectKey(), file);
                if (ref.kind() == DatasetKind.ARCHIVE) {
                    unzip(file, dir.resolve(EXTRACTED_DIR));
                }
                Files.createFile(dir.resolve(COMPLETE_MARKER));
            }
            return ref.kind() == DatasetKind.ARCHIVE ? dir.resolve(EXTRACTED_DIR) : file;
        }
    }

    private void download(String objectKey, Path target) throws IOException {
        Path temp = Files.createTempFile(target.getParent(), "download-", ".part");
        try (InputStream in = open(objectKey)) {
            Files.copy(in, temp, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private InputStream open(String objectKey) throws IOException {
        try {
            return client.getObject(GetObjectArgs.builder().bucket(bucket).object(objectKey).build());
        } catch (Exception e) {
            throw new IOException("Не удалось скачать набор данных из хранилища", e);
        }
    }

    private static void unzip(Path archive, Path target) throws IOException {
        Files.createDirectories(target);
        Path normalizedTarget = target.toAbsolutePath().normalize();
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(archive))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                Path out = normalizedTarget.resolve(entry.getName()).normalize();
                if (!out.startsWith(normalizedTarget)) {
                    throw new IOException("Архив содержит недопустимый путь: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(out);
                } else {
                    Files.createDirectories(out.getParent());
                    Files.copy(zip, out, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }
}
