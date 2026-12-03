package by.bsu.bioinfo.job.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(String scriptsDir, String fileServiceUrl, int maxExperimentRuns) {
}
