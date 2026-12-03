package by.bsu.bioinfo.job.web.dto;

import by.bsu.bioinfo.contracts.JobStatus;
import by.bsu.bioinfo.job.domain.Experiment;
import by.bsu.bioinfo.job.domain.Job;
import com.fasterxml.jackson.annotation.JsonRawValue;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class JobDtos {

    private JobDtos() {
    }

    public record SubmitJobRequest(String taskId, JsonNode params) {
    }

    public record SubmitExperimentRequest(String taskId, String title, JsonNode params, Map<String, List<JsonNode>> sweep) {
    }

    public record JobSummary(
            UUID id,
            String taskId,
            String taskTitle,
            JobStatus status,
            UUID experimentId,
            @JsonRawValue String params,
            String error,
            Instant createdAt,
            Instant finishedAt,
            Long durationMs
    ) {

        public static JobSummary of(Job job, String taskTitle) {
            return new JobSummary(job.getId(), job.getTaskId(), taskTitle, job.getStatus(), job.getExperimentId(),
                    job.getParams(), job.getError(), job.getCreatedAt(), job.getFinishedAt(), job.getDurationMs());
        }
    }

    public record JobDetails(
            UUID id,
            String taskId,
            String taskTitle,
            JobStatus status,
            UUID experimentId,
            @JsonRawValue String params,
            @JsonRawValue String result,
            String error,
            Instant createdAt,
            Instant startedAt,
            Instant finishedAt,
            Long durationMs
    ) {

        public static JobDetails of(Job job, String taskTitle) {
            return new JobDetails(job.getId(), job.getTaskId(), taskTitle, job.getStatus(), job.getExperimentId(),
                    job.getParams(), job.getResult(), job.getError(), job.getCreatedAt(), job.getStartedAt(),
                    job.getFinishedAt(), job.getDurationMs());
        }
    }

    public record ExperimentSummary(UUID id, String taskId, String taskTitle, String title, @JsonRawValue String sweep, Instant createdAt) {

        public static ExperimentSummary of(Experiment e, String taskTitle) {
            return new ExperimentSummary(e.getId(), e.getTaskId(), taskTitle, e.getTitle(), e.getSweep(), e.getCreatedAt());
        }
    }

    public record ExperimentDetails(ExperimentSummary experiment, List<JobDetails> jobs) {
    }

    public record PageResponse<T>(List<T> items, int page, int size, long total) {
    }

    public record TaskStats(String taskId, String taskTitle, Map<JobStatus, Long> byStatus, long total) {
    }
}
