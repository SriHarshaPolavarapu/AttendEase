
package com.attendence.service;

import com.attendence.entity.ImportBatch;
import com.attendence.entity.ImportRowError;
import com.attendence.repository.ImportBatchRepository;
import com.attendence.repository.ImportRowErrorRepository;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CsvPunchImportService {

    private final ImportBatchRepository importBatchRepository;
    private final ImportRowErrorRepository importRowErrorRepository;
    private final CsvPunchRowProcessor csvPunchRowProcessor;

    public CsvPunchImportService(
            ImportBatchRepository importBatchRepository,
            ImportRowErrorRepository importRowErrorRepository,
            CsvPunchRowProcessor csvPunchRowProcessor) {

        this.importBatchRepository = importBatchRepository;
        this.importRowErrorRepository = importRowErrorRepository;
        this.csvPunchRowProcessor = csvPunchRowProcessor;
    }

    public ImportBatch importCsv(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("CSV file is empty");
        }

        try {
            String fileHash = calculateSha256(file.getBytes());

            if (importBatchRepository.existsByFileSha256(fileHash)) {
                throw new IllegalStateException(
                        "This CSV file has already been imported"
                );
            }

            ImportBatch batch = new ImportBatch();
            batch.setFileName(file.getOriginalFilename());
            batch.setFileSha256(fileHash);
            batch.setTotalRows(0);
            batch.setAcceptedRows(0);
            batch.setRejectedRows(0);

            batch = importBatchRepository.saveAndFlush(batch);

            int totalRows = 0;
            int acceptedRows = 0;
            int rejectedRows = 0;

            CSVFormat format = CSVFormat.DEFAULT.builder()
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .setIgnoreEmptyLines(true)
                    .get();

            try (
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(
                                    file.getInputStream(),
                                    StandardCharsets.UTF_8
                            )
                    );
                    CSVParser parser = format.parse(reader)
            ) {

                Map<String, Integer> headers = parser.getHeaderMap();

                if (headers != null && !headers.isEmpty()) {
                    String firstHeader = headers.keySet()
                            .iterator()
                            .next();

                    if (firstHeader.startsWith("\uFEFF")) {
                        throw new IllegalArgumentException(
                                "Please save the CSV without a UTF-8 BOM"
                        );
                    }
                }

                if (headers == null ||
                        !headers.keySet().containsAll(
                                Set.of(
                                        "external_punch_id",
                                        "worker_id",
                                        "punch_type",
                                        "punched_at"
                                )
                        )) {
                    throw new IllegalArgumentException(
                            "CSV must contain external_punch_id, worker_id, punch_type and punched_at columns"
                    );
                }

                for (CSVRecord record : parser) {

                    totalRows++;

                    String rowData = record.stream()
                            .collect(Collectors.joining(","));

                    try {
                        String externalPunchId =
                                record.get("external_punch_id").trim();

                        Long workerId = Long.parseLong(
                                record.get("worker_id").trim()
                        );

                        String punchType =
                                record.get("punch_type")
                                        .trim()
                                        .toUpperCase();

                        OffsetDateTime punchedAt =
                                OffsetDateTime.parse(
                                        record.get("punched_at").trim()
                                );

                        csvPunchRowProcessor.processPunch(
                                workerId,
                                externalPunchId,
                                punchType,
                                punchedAt,
                                batch.getId()
                        );

                        acceptedRows++;

                    } catch (Exception exception) {

                        rejectedRows++;

                        ImportRowError error = new ImportRowError();
                        error.setImportBatch(batch);
                        error.setRowNumber(
                                (int) record.getRecordNumber() + 1
                        );
                        error.setRowData(rowData);
                        error.setRejectionReason(
                                exception.getMessage() == null
                                        ? "Invalid CSV row"
                                        : exception.getMessage()
                        );

                        importRowErrorRepository.save(error);
                    }
                }
            }

            batch.setTotalRows(totalRows);
            batch.setAcceptedRows(acceptedRows);
            batch.setRejectedRows(rejectedRows);

            return importBatchRepository.save(batch);

        } catch (IllegalStateException | IllegalArgumentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new RuntimeException(
                    "CSV import failed: " + exception.getMessage(),
                    exception
            );
        }
    }

    private String calculateSha256(byte[] fileBytes) throws Exception {

        MessageDigest digest = MessageDigest.getInstance("SHA-256");

        byte[] hash = digest.digest(fileBytes);

        return HexFormat.of().formatHex(hash);
    }
}
