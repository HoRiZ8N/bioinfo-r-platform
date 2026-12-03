package by.bsu.bioinfo.job.messaging;

import by.bsu.bioinfo.job.web.dto.JobDtos.JobSummary;

import java.util.UUID;

public record JobUpdatedEvent(UUID userId, JobSummary job) {
}
