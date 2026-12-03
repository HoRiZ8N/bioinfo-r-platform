package by.bsu.bioinfo.executor.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

@ConfigurationProperties(prefix = "app")
public record ExecutorProperties(
        Path scriptsDir,
        Path workDir,
        Path cacheDir,
        String rscript,
        Storage storage
) {

    public record Storage(String endpoint, String accessKey, String secretKey, String bucket) {
    }
}
