package by.bsu.bioinfo.job.web;

import by.bsu.bioinfo.job.service.ExperimentService;
import by.bsu.bioinfo.job.web.dto.JobDtos.ExperimentDetails;
import by.bsu.bioinfo.job.web.dto.JobDtos.ExperimentSummary;
import by.bsu.bioinfo.job.web.dto.JobDtos.PageResponse;
import by.bsu.bioinfo.job.web.dto.JobDtos.SubmitExperimentRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/experiments")
public class ExperimentController {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final ExperimentService service;

    public ExperimentController(ExperimentService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ExperimentDetails submit(@RequestHeader(USER_ID_HEADER) UUID userId, @RequestBody SubmitExperimentRequest request) {
        return service.submit(userId, request);
    }

    @GetMapping
    public PageResponse<ExperimentSummary> list(@RequestHeader(USER_ID_HEADER) UUID userId,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return service.list(userId, page, size);
    }

    @GetMapping("/{id}")
    public ExperimentDetails get(@RequestHeader(USER_ID_HEADER) UUID userId, @PathVariable UUID id) {
        return service.get(userId, id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader(USER_ID_HEADER) UUID userId, @PathVariable UUID id) {
        service.delete(userId, id);
    }
}
