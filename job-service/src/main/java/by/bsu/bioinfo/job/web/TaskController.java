package by.bsu.bioinfo.job.web;

import by.bsu.bioinfo.job.catalog.TaskCatalog;
import by.bsu.bioinfo.job.catalog.TaskDefinition;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    public record TaskSummary(String id, int order, String title, String summary) {
    }

    private final TaskCatalog catalog;

    public TaskController(TaskCatalog catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    public List<TaskSummary> list() {
        return catalog.all().stream().map(t -> new TaskSummary(t.id(), t.order(), t.title(), t.summary())).toList();
    }

    @GetMapping("/{id}")
    public JsonNode get(@PathVariable String id) {
        TaskDefinition task = catalog.get(id);
        return task.manifest();
    }
}
