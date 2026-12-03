package by.bsu.bioinfo.file.web;

import by.bsu.bioinfo.contracts.DatasetKind;
import by.bsu.bioinfo.file.domain.Dataset;
import by.bsu.bioinfo.file.service.DatasetService;
import by.bsu.bioinfo.file.web.dto.DatasetResponse;
import by.bsu.bioinfo.file.web.dto.SequenceResponse;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/datasets")
public class DatasetController {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final DatasetService service;

    public DatasetController(DatasetService service) {
        this.service = service;
    }

    @GetMapping
    public List<DatasetResponse> list(@RequestHeader(USER_ID_HEADER) UUID userId,
                                      @RequestParam(required = false) DatasetKind kind) {
        return service.list(userId, kind);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DatasetResponse upload(@RequestHeader(USER_ID_HEADER) UUID userId,
                                  @RequestPart("file") MultipartFile file,
                                  @RequestParam(required = false) DatasetKind kind) throws IOException {
        if (file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Файл пустой");
        }
        Path temp = Files.createTempFile("upload-", ".bin");
        try {
            file.transferTo(temp);
            return service.register(userId, file.getOriginalFilename(), kind, temp);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @GetMapping("/{id}/sequences")
    public List<SequenceResponse> sequences(@RequestHeader(USER_ID_HEADER) UUID userId,
                                            @PathVariable UUID id,
                                            @RequestParam(defaultValue = "") String q) {
        return service.searchSequences(userId, id, q);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<StreamingResponseBody> download(@RequestHeader(USER_ID_HEADER) UUID userId, @PathVariable UUID id) {
        Dataset dataset = service.get(userId, id);
        StreamingResponseBody body = out -> {
            try (InputStream in = service.open(dataset)) {
                in.transferTo(out);
            }
        };
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(dataset.getName(), StandardCharsets.UTF_8).build().toString())
                .contentLength(dataset.getSizeBytes())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader(USER_ID_HEADER) UUID userId, @PathVariable UUID id) {
        service.delete(userId, id);
    }
}
