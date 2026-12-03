package by.bsu.bioinfo.contracts;

import java.time.Instant;
import java.util.UUID;

public record JobStatusEvent(
        UUID jobId,
        JobStatus status,
        String resultJson,
        String error,
        Instant timestamp,
        Long durationMs
) {

    public static JobStatusEvent running(UUID jobId) {
        return new JobStatusEvent(jobId, JobStatus.RUNNING, null, null, Instant.now(), null);
    }

    public static JobStatusEvent succeeded(UUID jobId, String resultJson, long durationMs) {
        return new JobStatusEvent(jobId, JobStatus.SUCCEEDED, resultJson, null, Instant.now(), durationMs);
    }

    public static JobStatusEvent failed(UUID jobId, String error, long durationMs) {
        return new JobStatusEvent(jobId, JobStatus.FAILED, null, error, Instant.now(), durationMs);
    }
}
