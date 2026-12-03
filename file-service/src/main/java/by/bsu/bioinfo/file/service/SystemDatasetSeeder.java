package by.bsu.bioinfo.file.service;

import by.bsu.bioinfo.file.repository.DatasetRepository;
import by.bsu.bioinfo.file.storage.ObjectStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

@Component
public class SystemDatasetSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SystemDatasetSeeder.class);

    private final ObjectStorage storage;
    private final DatasetRepository datasets;
    private final DatasetService service;
    private final Path seedDir;

    public SystemDatasetSeeder(ObjectStorage storage, DatasetRepository datasets, DatasetService service,
                               @Value("${app.seed-dir:}") String seedDir) {
        this.storage = storage;
        this.datasets = datasets;
        this.service = service;
        this.seedDir = seedDir.isBlank() ? null : Path.of(seedDir);
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        storage.ensureBucket();
        if (seedDir == null || !Files.isDirectory(seedDir)) {
            return;
        }
        List<Path> files;
        try (Stream<Path> stream = Files.list(seedDir)) {
            files = stream.filter(Files::isRegularFile)
                    .filter(p -> !p.getFileName().toString().startsWith("."))
                    .filter(p -> !p.getFileName().toString().equalsIgnoreCase("README.md"))
                    .sorted()
                    .toList();
        }
        for (Path file : files) {
            String name = file.getFileName().toString();
            if (!datasets.existsByOwnerIdIsNullAndName(name)) {
                service.register(null, name, null, file);
                log.info("Registered system dataset {}", name);
            }
        }
    }
}
