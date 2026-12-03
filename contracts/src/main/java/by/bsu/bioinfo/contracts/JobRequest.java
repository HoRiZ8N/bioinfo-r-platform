package by.bsu.bioinfo.contracts;

import java.util.Map;
import java.util.UUID;

public record JobRequest(
        UUID jobId,
        String taskId,
        String paramsJson,
        Map<String, DatasetRef> datasets,
        int timeoutSec
) {
}
