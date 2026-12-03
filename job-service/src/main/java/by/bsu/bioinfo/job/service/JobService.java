package by.bsu.bioinfo.job.service;

import by.bsu.bioinfo.contracts.JobRequest;
import by.bsu.bioinfo.contracts.JobStatus;
import by.bsu.bioinfo.contracts.JobStatusEvent;
import by.bsu.bioinfo.job.catalog.TaskCatalog;
import by.bsu.bioinfo.job.catalog.TaskDefinition;
import by.bsu.bioinfo.job.domain.Job;
import by.bsu.bioinfo.job.messaging.JobQueuedEvent;
import by.bsu.bioinfo.job.messaging.JobUpdatedEvent;
import by.bsu.bioinfo.job.repository.JobRepository;
import by.bsu.bioinfo.job.web.ApiException;
import by.bsu.bioinfo.job.web.dto.JobDtos.JobDetails;
import by.bsu.bioinfo.job.web.dto.JobDtos.JobSummary;
import by.bsu.bioinfo.job.web.dto.JobDtos.PageResponse;
import by.bsu.bioinfo.job.web.dto.JobDtos.TaskStats;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class JobService {

    private final JobRepository jobs;
    private final TaskCatalog catalog;
    private final ParamNormalizer normalizer;
    private final ApplicationEventPublisher events;

    public JobService(JobRepository jobs, TaskCatalog catalog, ParamNormalizer normalizer,
                      ApplicationEventPublisher events) {
        this.jobs = jobs;
        this.catalog = catalog;
        this.normalizer = normalizer;
        this.events = events;
    }

    @Transactional
    public JobDetails submit(UUID userId, String taskId, JsonNode params) {
        return JobDetails.of(enqueue(userId, catalog.get(taskId), params, null), catalog.titleOf(taskId));
    }

    @Transactional
    public Job enqueue(UUID userId, TaskDefinition task, JsonNode params, UUID experimentId) {
        ParamNormalizer.Normalized normalized = normalizer.normalize(userId, task, params);
        String paramsJson = normalized.values().toString();
        Job job = jobs.save(new Job(userId, task.id(), experimentId, paramsJson));
        events.publishEvent(new JobQueuedEvent(new JobRequest(job.getId(), task.id(), paramsJson, normalized.datasets(), task.timeoutSec())));
        return job;
    }

    @Transactional(readOnly = true)
    public PageResponse<JobSummary> history(UUID userId, String taskId, int page, int size) {
        Page<Job> result = jobs.findStandalone(userId, taskId, PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100)));
        return new PageResponse<>(result.map(j -> JobSummary.of(j, catalog.titleOf(j.getTaskId()))).getContent(),
                result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public JobDetails get(UUID userId, UUID jobId) {
        Job job = find(userId, jobId);
        return JobDetails.of(job, catalog.titleOf(job.getTaskId()));
    }

    @Transactional
    public void delete(UUID userId, UUID jobId) {
        Job job = find(userId, jobId);
        if (!job.getStatus().isFinal()) {
            throw new ApiException(HttpStatus.CONFLICT, "Нельзя удалить задачу, которая ещё выполняется");
        }
        jobs.delete(job);
    }

    @Transactional
    public void applyStatus(JobStatusEvent event) {
        jobs.findById(event.jobId()).ifPresent(job -> {
            if (job.getStatus().isFinal()) {
                return;
            }
            switch (event.status()) {
                case RUNNING -> job.markRunning(event.timestamp());
                case SUCCEEDED -> job.markSucceeded(event.resultJson(), event.timestamp(), event.durationMs());
                case FAILED -> job.markFailed(event.error(), event.timestamp(), event.durationMs());
                case QUEUED -> {
                }
            }
            events.publishEvent(new JobUpdatedEvent(job.getUserId(), JobSummary.of(job, catalog.titleOf(job.getTaskId()))));
        });
    }

    @Transactional(readOnly = true)
    public List<TaskStats> stats(UUID userId) {
        Map<String, Map<JobStatus, Long>> grouped = new LinkedHashMap<>();
        catalog.all().forEach(t -> grouped.put(t.id(), new EnumMap<>(JobStatus.class)));
        for (Object[] row : jobs.countByTaskAndStatus(userId)) {
            grouped.computeIfAbsent((String) row[0], k -> new EnumMap<>(JobStatus.class))
                    .put((JobStatus) row[1], (Long) row[2]);
        }
        return grouped.entrySet().stream()
                .map(e -> new TaskStats(e.getKey(), catalog.titleOf(e.getKey()), e.getValue(),
                        e.getValue().values().stream().mapToLong(Long::longValue).sum()))
                .toList();
    }

    private Job find(UUID userId, UUID jobId) {
        return jobs.findByIdAndUserId(jobId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Запуск не найден"));
    }
}
