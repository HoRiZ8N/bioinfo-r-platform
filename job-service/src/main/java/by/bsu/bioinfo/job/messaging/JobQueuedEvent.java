package by.bsu.bioinfo.job.messaging;

import by.bsu.bioinfo.contracts.JobRequest;

public record JobQueuedEvent(JobRequest request) {
}
