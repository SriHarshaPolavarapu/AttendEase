
package com.attendence.service;

import com.attendence.entity.ImportBatch;
import com.attendence.entity.ImportRowError;
import com.attendence.repository.ImportBatchRepository;
import com.attendence.repository.ImportRowErrorRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CsvPunchImportServiceTest {

    @Mock
    private ImportBatchRepository importBatchRepository;

    @Mock
    private ImportRowErrorRepository importRowErrorRepository;

    @Mock
    private CsvPunchRowProcessor csvPunchRowProcessor;

    @InjectMocks
    private CsvPunchImportService csvPunchImportService;

    private MockMultipartFile createCsv(String content) {
        return new MockMultipartFile(
                "file",
                "test.csv",
                "text/csv",
                content.getBytes(StandardCharsets.UTF_8)
        );
    }

    @BeforeEach
    void setUp() {
        lenient().when(importBatchRepository.saveAndFlush(any(ImportBatch.class)))
                .thenAnswer(invocation -> {
                    ImportBatch batch = invocation.getArgument(0);

                    try {
                        var field = ImportBatch.class.getDeclaredField("id");
                        field.setAccessible(true);
                        field.set(batch, 1L);
                    } catch (Exception exception) {
                        throw new RuntimeException(exception);
                    }

                    return batch;
                });

        lenient().when(importBatchRepository.save(any(ImportBatch.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void shouldRejectEmptyCsv() {
        MockMultipartFile file = createCsv("");

        assertThrows(
                IllegalArgumentException.class,
                () -> csvPunchImportService.importCsv(file)
        );

        verifyNoInteractions(csvPunchRowProcessor);
    }

    @Test
    void shouldRejectDuplicateCsv() {
        String content =
                "external_punch_id,worker_id,punch_type,punched_at\n" +
                "TEST-001,1,IN,2026-12-22T09:00:00+05:30\n";

        when(importBatchRepository.existsByFileSha256(anyString()))
                .thenReturn(true);

        assertThrows(
                IllegalStateException.class,
                () -> csvPunchImportService.importCsv(createCsv(content))
        );

        verify(importBatchRepository, never())
                .saveAndFlush(any(ImportBatch.class));
    }

    @Test
    void shouldImportValidCsv() {
        String content =
                "external_punch_id,worker_id,punch_type,punched_at\n" +
                "TEST-002,1,IN,2026-12-22T09:00:00+05:30\n";

        when(importBatchRepository.existsByFileSha256(anyString()))
                .thenReturn(false);

        ImportBatch result =
                csvPunchImportService.importCsv(createCsv(content));

        assertEquals(1, result.getTotalRows());
        assertEquals(1, result.getAcceptedRows());
        assertEquals(0, result.getRejectedRows());

        verify(csvPunchRowProcessor).processPunch(
                eq(1L),
                eq("TEST-002"),
                eq("IN"),
                any(),
                eq(1L)
        );
    }

    @Test
    void shouldRejectInvalidWorker() {
        String content =
                "external_punch_id,worker_id,punch_type,punched_at\n" +
                "TEST-003,999,IN,2026-12-22T09:00:00+05:30\n";

        when(importBatchRepository.existsByFileSha256(anyString()))
                .thenReturn(false);

        doThrow(new IllegalArgumentException("Worker not found"))
                .when(csvPunchRowProcessor)
                .processPunch(anyLong(), anyString(), anyString(), any(), anyLong());

        ImportBatch result =
                csvPunchImportService.importCsv(createCsv(content));

        assertEquals(0, result.getAcceptedRows());
        assertEquals(1, result.getRejectedRows());

        verify(importRowErrorRepository).save(any(ImportRowError.class));
    }

    @Test
    void shouldRejectInvalidPunchType() {
        String content =
                "external_punch_id,worker_id,punch_type,punched_at\n" +
                "TEST-004,1,BREAK,2026-12-22T09:00:00+05:30\n";

        when(importBatchRepository.existsByFileSha256(anyString()))
                .thenReturn(false);

        doThrow(new IllegalArgumentException("Punch type must be IN or OUT"))
                .when(csvPunchRowProcessor)
                .processPunch(anyLong(), anyString(), anyString(), any(), anyLong());

        ImportBatch result =
                csvPunchImportService.importCsv(createCsv(content));

        assertEquals(1, result.getRejectedRows());
        assertEquals(0, result.getAcceptedRows());
    }

    @Test
    void shouldRejectInvalidDateTime() {
        String content =
                "external_punch_id,worker_id,punch_type,punched_at\n" +
                "TEST-005,1,IN,INVALID-DATE\n";

        when(importBatchRepository.existsByFileSha256(anyString()))
                .thenReturn(false);

        ImportBatch result =
                csvPunchImportService.importCsv(createCsv(content));

        assertEquals(1, result.getRejectedRows());

        verify(csvPunchRowProcessor, never())
                .processPunch(anyLong(), anyString(), anyString(), any(), anyLong());
    }

    @Test
    void shouldRejectMissingRequiredHeaders() {
        String content =
                "external_punch_id,worker_id,punch_type\n" +
                "TEST-006,1,IN\n";

        when(importBatchRepository.existsByFileSha256(anyString()))
                .thenReturn(false);

        assertThrows(
                IllegalArgumentException.class,
                () -> csvPunchImportService.importCsv(createCsv(content))
        );
    }

    @Test
    void shouldRejectUtf8Bom() {
        String content =
                "\uFEFFexternal_punch_id,worker_id,punch_type,punched_at\n" +
                "TEST-007,1,IN,2026-12-22T09:00:00+05:30\n";

        when(importBatchRepository.existsByFileSha256(anyString()))
                .thenReturn(false);

        assertThrows(
                IllegalArgumentException.class,
                () -> csvPunchImportService.importCsv(createCsv(content))
        );
    }
}
