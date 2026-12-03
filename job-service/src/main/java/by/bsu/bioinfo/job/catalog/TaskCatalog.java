package by.bsu.bioinfo.job.catalog;

import by.bsu.bioinfo.contracts.DatasetKind;
import by.bsu.bioinfo.job.config.AppProperties;
import by.bsu.bioinfo.job.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class TaskCatalog {

    private static final String MANIFEST = "manifest.json";

    private final Map<String, TaskDefinition> tasks;

    public TaskCatalog(AppProperties properties, JsonMapper mapper) {
        this.tasks = load(Path.of(properties.scriptsDir()), mapper);
    }

    public List<TaskDefinition> all() {
        return tasks.values().stream().sorted(Comparator.comparingInt(TaskDefinition::order)).toList();
    }

    public TaskDefinition get(String id) {
        TaskDefinition task = tasks.get(id);
        if (task == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Задача не найдена: " + id);
        }
        return task;
    }

    public String titleOf(String id) {
        TaskDefinition task = tasks.get(id);
        return task == null ? id : task.title();
    }

    private static Map<String, TaskDefinition> load(Path root, JsonMapper mapper) {
        try (Stream<Path> dirs = Files.list(root)) {
            return dirs.map(dir -> dir.resolve(MANIFEST))
                    .filter(Files::isRegularFile)
                    .map(file -> parse(mapper.readTree(file.toFile())))
                    .collect(Collectors.toMap(TaskDefinition::id, Function.identity()));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read task manifests from " + root, e);
        }
    }

    private static TaskDefinition parse(JsonNode m) {
        List<ParamDefinition> params = m.get("params").valueStream().map(TaskCatalog::param).toList();
        LinkedHashSet<String> sweepable = m.path("sweepable").valueStream()
                .map(JsonNode::asString)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<List<String>> requireOneOf = m.path("requireOneOf").valueStream()
                .map(group -> group.valueStream().map(JsonNode::asString).toList())
                .toList();
        return new TaskDefinition(
                m.get("id").asString(),
                m.path("order").asInt(),
                m.get("title").asString(),
                m.path("summary").asString(""),
                m.path("timeoutSec").asInt(120),
                params,
                sweepable,
                requireOneOf,
                m
        );
    }

    private static ParamDefinition param(JsonNode p) {
        return new ParamDefinition(
                p.get("name").asString(),
                p.path("label").asString(p.get("name").asString()),
                ParamDefinition.ParamType.of(p.get("type").asString()),
                p.path("required").asBoolean(false),
                p.has("default") ? p.get("default") : null,
                p.path("options").valueStream().map(JsonNode::asString).toList(),
                p.has("min") ? p.get("min").asDouble() : null,
                p.has("max") ? p.get("max").asDouble() : null,
                p.has("datasetKind") ? DatasetKind.valueOf(p.get("datasetKind").asString()) : null
        );
    }
}
