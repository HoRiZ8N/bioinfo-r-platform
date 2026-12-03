package by.bsu.bioinfo.executor.runner;

import by.bsu.bioinfo.contracts.DatasetRef;
import by.bsu.bioinfo.contracts.JobMessaging;
import by.bsu.bioinfo.contracts.JobRequest;
import by.bsu.bioinfo.contracts.JobStatusEvent;
import by.bsu.bioinfo.executor.config.ExecutorProperties;
import by.bsu.bioinfo.executor.dataset.DatasetCache;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.FileSystemUtils;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@Component
public class JobExecutor {

    private static final Logger log = LoggerFactory.getLogger(JobExecutor.class);

    private final RScriptRunner runner;
    private final DatasetCache datasets;
    private final RabbitTemplate rabbit;
    private final JsonMapper mapper;
    private final Path workRoot;

    public JobExecutor(RScriptRunner runner, DatasetCache datasets, RabbitTemplate rabbit, JsonMapper mapper,
                       ExecutorProperties properties) {
        this.runner = runner;
        this.datasets = datasets;
        this.rabbit = rabbit;
        this.mapper = mapper;
        this.workRoot = properties.workDir();
    }

    @RabbitListener(queues = JobMessaging.REQUEST_QUEUE, concurrency = "${app.concurrency:2}")
    public void execute(JobRequest request) {
        long started = System.currentTimeMillis();
        publish(JobStatusEvent.running(request.jobId()));
        Path workDir = workRoot.resolve(request.jobId().toString());
        try {
            RScriptRunner.Outcome outcome = run(request, workDir);
            long duration = System.currentTimeMillis() - started;
            switch (outcome) {
                case RScriptRunner.Success s -> publish(JobStatusEvent.succeeded(request.jobId(), s.resultJson(), duration));
                case RScriptRunner.Failure f -> publish(JobStatusEvent.failed(request.jobId(), f.message(), duration));
            }
            log.info("Job {} ({}) finished in {} ms: {}", request.jobId(), request.taskId(), duration, outcome.getClass().getSimpleName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            publish(JobStatusEvent.failed(request.jobId(), "Выполнение прервано", System.currentTimeMillis() - started));
        } catch (Exception e) {
            log.warn("Job {} failed", request.jobId(), e);
            publish(JobStatusEvent.failed(request.jobId(), e.getMessage(), System.currentTimeMillis() - started));
        } finally {
            deleteQuietly(workDir);
        }
    }

    private RScriptRunner.Outcome run(JobRequest request, Path workDir) throws IOException, InterruptedException {
        Path labDir = runner.labDir(request.taskId());
        Path outDir = Files.createDirectories(workDir.resolve("out"));
        ObjectNode params = (ObjectNode) mapper.readTree(request.paramsJson());
        for (Map.Entry<String, DatasetRef> entry : request.datasets().entrySet()) {
            params.put(entry.getKey(), datasets.materialize(entry.getValue()).toAbsolutePath().toString());
        }
        Path paramsFile = workDir.resolve("params.json");
        mapper.writeValue(paramsFile.toFile(), params);
        return runner.run(labDir, paramsFile, outDir, request.timeoutSec());
    }

    private void publish(JobStatusEvent event) {
        rabbit.convertAndSend(JobMessaging.EXCHANGE, JobMessaging.STATUS_ROUTING_KEY, event);
    }

    private static void deleteQuietly(Path dir) {
        try {
            FileSystemUtils.deleteRecursively(dir);
        } catch (IOException e) {
            log.warn("Cannot delete work dir {}", dir, e);
        }
    }
}
