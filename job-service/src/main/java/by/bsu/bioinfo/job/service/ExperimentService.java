package by.bsu.bioinfo.job.service;

import by.bsu.bioinfo.job.catalog.TaskCatalog;
import by.bsu.bioinfo.job.catalog.TaskDefinition;
import by.bsu.bioinfo.job.config.AppProperties;
import by.bsu.bioinfo.job.domain.Experiment;
import by.bsu.bioinfo.job.repository.ExperimentRepository;
import by.bsu.bioinfo.job.repository.JobRepository;
import by.bsu.bioinfo.job.web.ApiException;
import by.bsu.bioinfo.job.web.dto.JobDtos.ExperimentDetails;
import by.bsu.bioinfo.job.web.dto.JobDtos.ExperimentSummary;
import by.bsu.bioinfo.job.web.dto.JobDtos.JobDetails;
import by.bsu.bioinfo.job.web.dto.JobDtos.PageResponse;
import by.bsu.bioinfo.job.web.dto.JobDtos.SubmitExperimentRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ExperimentService {

    private final ExperimentRepository experiments;
    private final JobRepository jobs;
    private final JobService jobService;
    private final TaskCatalog catalog;
    private final JsonMapper mapper;
    private final int maxRuns;

    public ExperimentService(ExperimentRepository experiments, JobRepository jobs, JobService jobService,
                             TaskCatalog catalog, JsonMapper mapper, AppProperties properties) {
        this.experiments = experiments;
        this.jobs = jobs;
        this.jobService = jobService;
        this.catalog = catalog;
        this.mapper = mapper;
        this.maxRuns = properties.maxExperimentRuns();
    }

    @Transactional
    public ExperimentDetails submit(UUID userId, SubmitExperimentRequest request) {
        TaskDefinition task = catalog.get(request.taskId());
        Map<String, List<JsonNode>> sweep = request.sweep() == null ? Map.of() : request.sweep();
        if (sweep.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Задайте хотя бы один варьируемый параметр");
        }
        sweep.forEach((name, values) -> {
            if (!task.sweepable().contains(name)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Параметр " + name + " нельзя варьировать");
            }
            if (values == null || values.isEmpty()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Задайте значения параметра " + name);
            }
        });
        List<ObjectNode> combinations = combinations(base(request.params()), sweep);
        if (combinations.size() > maxRuns) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Слишком много комбинаций: " + combinations.size() + ", максимум " + maxRuns);
        }
        String title = request.title() == null || request.title().isBlank()
                ? task.title() + ": " + String.join(", ", sweep.keySet())
                : request.title().trim();
        Experiment experiment = experiments.save(new Experiment(userId, task.id(), title, mapper.writeValueAsString(sweep)));
        List<JobDetails> created = combinations.stream()
                .map(params -> JobDetails.of(jobService.enqueue(userId, task, params, experiment.getId()), task.title()))
                .toList();
        return new ExperimentDetails(ExperimentSummary.of(experiment, task.title()), created);
    }

    @Transactional(readOnly = true)
    public PageResponse<ExperimentSummary> list(UUID userId, int page, int size) {
        Page<Experiment> result = experiments.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100)));
        return new PageResponse<>(result.map(e -> ExperimentSummary.of(e, catalog.titleOf(e.getTaskId()))).getContent(),
                result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public ExperimentDetails get(UUID userId, UUID experimentId) {
        Experiment experiment = find(userId, experimentId);
        String title = catalog.titleOf(experiment.getTaskId());
        List<JobDetails> runs = jobs.findByExperimentIdOrderByCreatedAtAsc(experimentId).stream()
                .map(j -> JobDetails.of(j, title))
                .toList();
        return new ExperimentDetails(ExperimentSummary.of(experiment, title), runs);
    }

    @Transactional
    public void delete(UUID userId, UUID experimentId) {
        experiments.delete(find(userId, experimentId));
    }

    private Experiment find(UUID userId, UUID experimentId) {
        return experiments.findByIdAndUserId(experimentId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Эксперимент не найден"));
    }

    private ObjectNode base(JsonNode params) {
        return params != null && params.isObject() ? (ObjectNode) params.deepCopy() : mapper.createObjectNode();
    }

    private List<ObjectNode> combinations(ObjectNode base, Map<String, List<JsonNode>> sweep) {
        List<ObjectNode> result = new ArrayList<>(List.of(base));
        for (Map.Entry<String, List<JsonNode>> entry : sweep.entrySet()) {
            List<ObjectNode> next = new ArrayList<>();
            for (ObjectNode partial : result) {
                for (JsonNode value : entry.getValue()) {
                    ObjectNode copy = partial.deepCopy();
                    copy.set(entry.getKey(), value);
                    next.add(copy);
                }
            }
            result = next;
            if (result.size() > maxRuns) {
                break;
            }
        }
        return result;
    }
}
