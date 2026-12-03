package by.bsu.bioinfo.executor.runner;

import by.bsu.bioinfo.executor.config.ExecutorProperties;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class RScriptRunner {

    private static final String ENTRYPOINT = "common/entrypoint.R";
    private static final int ERROR_TAIL_CHARS = 2000;

    public sealed interface Outcome permits Success, Failure {
    }

    public record Success(String resultJson) implements Outcome {
    }

    public record Failure(String message) implements Outcome {
    }

    private final ExecutorProperties properties;

    public RScriptRunner(ExecutorProperties properties) {
        this.properties = properties;
    }

    public Path labDir(String taskId) {
        Path scripts = properties.scriptsDir().toAbsolutePath().normalize();
        Path dir = scripts.resolve(taskId).normalize();
        if (!dir.startsWith(scripts) || !Files.isRegularFile(dir.resolve("algorithm.R"))) {
            throw new IllegalArgumentException("Неизвестная задача: " + taskId);
        }
        return dir;
    }

    public Outcome run(Path labDir, Path paramsFile, Path outDir, int timeoutSec) throws IOException, InterruptedException {
        Path log = outDir.resolveSibling("r.log");
        ProcessBuilder builder = new ProcessBuilder(List.of(
                properties.rscript(),
                properties.scriptsDir().resolve(ENTRYPOINT).toString(),
                labDir.toString(),
                paramsFile.toString(),
                outDir.toString()))
                .redirectErrorStream(true)
                .redirectOutput(log.toFile());
        builder.environment().put("LANG", "C.UTF-8");
        Process process = builder.start();
        if (!process.waitFor(timeoutSec, TimeUnit.SECONDS)) {
            process.descendants().forEach(ProcessHandle::destroyForcibly);
            process.destroyForcibly();
            return new Failure("Превышено время выполнения: " + timeoutSec + " с");
        }
        Path result = outDir.resolve("result.json");
        if (process.exitValue() == 0 && Files.exists(result)) {
            return new Success(Files.readString(result, StandardCharsets.UTF_8));
        }
        Path error = outDir.resolve("error.txt");
        if (Files.exists(error)) {
            return new Failure(Files.readString(error, StandardCharsets.UTF_8).strip());
        }
        return new Failure("R завершился с кодом " + process.exitValue() + ": " + tail(log));
    }

    private static String tail(Path log) throws IOException {
        String text = Files.exists(log) ? Files.readString(log, StandardCharsets.UTF_8).strip() : "";
        return text.length() > ERROR_TAIL_CHARS ? text.substring(text.length() - ERROR_TAIL_CHARS) : text;
    }
}
