
package com.attendence.controller;

import com.attendence.entity.ImportBatch;
import com.attendence.entity.ImportRowError;
import com.attendence.repository.ImportBatchRepository;
import com.attendence.repository.ImportRowErrorRepository;
import com.attendence.service.CsvPunchImportService;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/punches")
public class CsvPunchImportController {

    private final CsvPunchImportService csvPunchImportService;
    private final ImportBatchRepository importBatchRepository;
    private final ImportRowErrorRepository importRowErrorRepository;

    public CsvPunchImportController(
            CsvPunchImportService csvPunchImportService,
            ImportBatchRepository importBatchRepository,
            ImportRowErrorRepository importRowErrorRepository) {

        this.csvPunchImportService = csvPunchImportService;
        this.importBatchRepository = importBatchRepository;
        this.importRowErrorRepository = importRowErrorRepository;
    }

    @PostMapping(
            value = "/import",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<?> importCsv(
            @RequestParam("file") MultipartFile file) {

        ImportBatch batch = csvPunchImportService.importCsv(file);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of(
                        "message", "CSV import completed",
                        "batchId", batch.getId(),
                        "fileName", batch.getFileName(),
                        "totalRows", batch.getTotalRows(),
                        "acceptedRows", batch.getAcceptedRows(),
                        "rejectedRows", batch.getRejectedRows()
                ));
    }

    @GetMapping("/import/{batchId}/errors")
    public ResponseEntity<?> getRejectedRows(
            @PathVariable Long batchId) {

        if (!importBatchRepository.existsById(batchId)) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "error", "Import batch not found"
                    ));
        }

        List<ImportRowError> errors =
                importRowErrorRepository
                        .findByImportBatchIdOrderByRowNumberAsc(batchId);

        List<Map<String, Object>> result = errors.stream()
                .map(error -> Map.<String, Object>of(
                        "id", error.getId(),
                        "rowNumber", error.getRowNumber(),
                        "rowData", error.getRowData(),
                        "rejectionReason", error.getRejectionReason()
                ))
                .toList();

        return ResponseEntity.ok(Map.of(
                "batchId", batchId,
                "rejectedRows", result
        ));
    }
}
