package by.bsu.bioinfo.job.web;

import by.bsu.bioinfo.job.service.JobEventHub;
import by.bsu.bioinfo.job.service.JobService;
import by.bsu.bioinfo.job.web.dto.JobDtos.JobDetails;
import by.bsu.bioinfo.job.web.dto.JobDtos.JobSummary;
import by.bsu.bioinfo.job.web.dto.JobDtos.PageResponse;
import by.bsu.bioinfo.job.web.dto.JobDtos.SubmitJobRequest;
import by.bsu.bioinfo.job.web.dto.JobDtos.TaskStats;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.UUID;

@RestController
public class JobController {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final JobService jobService;
    private final JobEventHub hub;

    public JobController(JobService jobService, JobEventHub hub) {
        this.jobService = jobService;
        this.hub = hub;
    }

    @PostMapping("/api/jobs")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public JobDetails submit(@RequestHeader(USER_ID_HEADER) UUID userId, @RequestBody SubmitJobRequest request) {
        return jobService.submit(userId, request.taskId(), request.params());
    }

    @GetMapping("/api/jobs")
    public PageResponse<JobSummary> history(@RequestHeader(USER_ID_HEADER) UUID userId,
                                            @RequestParam(required = false) String taskId,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return jobService.history(userId, taskId, page, size);
    }

    @GetMapping(path = "/api/jobs/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestHeader(USER_ID_HEADER) UUID userId) {
        return hub.subscribe(userId);
    }

    @GetMapping("/api/jobs/{id}")
    public JobDetails get(@RequestHeader(USER_ID_HEADER) UUID userId, @PathVariable UUID id) {
        return jobService.get(userId, id);
    }

    @DeleteMapping("/api/jobs/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader(USER_ID_HEADER) UUID userId, @PathVariable UUID id) {
        jobService.delete(userId, id);
    }

    @GetMapping("/api/stats")
    public List<TaskStats> stats(@RequestHeader(USER_ID_HEADER) UUID userId) {
        return jobService.stats(userId);
    }
}
