package by.bsu.bioinfo.file.web;

import by.bsu.bioinfo.contracts.DatasetRef;
import by.bsu.bioinfo.file.service.DatasetService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/internal/datasets")
public class InternalDatasetController {

    private final DatasetService service;

    public InternalDatasetController(DatasetService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public DatasetRef resolve(@PathVariable UUID id, @RequestParam UUID userId) {
        return service.resolve(userId, id);
    }
}
