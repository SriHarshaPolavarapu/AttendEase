
package com.attendence.controller;

import com.attendence.dto.PunchResponse;
import com.attendence.entity.Punch;
import com.attendence.service.PunchService;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/punches")
@CrossOrigin(origins = "http://localhost:5173")
public class PunchController {

    private final PunchService punchService;

    public PunchController(PunchService punchService) {
        this.punchService = punchService;
    }

    @PostMapping
    public Punch createPunch(@RequestBody PunchRequest request) {
        return punchService.createPunch(
                request.getWorkerId(),
                request.getExternalPunchId(),
                request.getPunchType(),
                request.getPunchedAt()
        );
    }

    @GetMapping("/worker/{workerId}")
    public List<PunchResponse> getWorkerPunches(
            @PathVariable Long workerId
    ) {
        return punchService.getWorkerPunches(workerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @GetMapping
    public List<PunchResponse> getAllPunches() {
        return punchService.getAllPunches()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private PunchResponse toResponse(Punch punch) {
        return new PunchResponse(
                punch.getId(),
                punch.getExternalPunchId(),
                punch.getWorker().getId(),
                punch.getWorker().getFullName(),
                punch.getWorker().getWorkerCode(),
                punch.getPunchType(),
                punch.getPunchedAt(),
                punch.getReceivedAt(),
                punch.getImportBatchId()
        );
    }

    public static class PunchRequest {
        private Long workerId;
        private String externalPunchId;
        private String punchType;
        private OffsetDateTime punchedAt;

        public Long getWorkerId() {
            return workerId;
        }

        public void setWorkerId(Long workerId) {
            this.workerId = workerId;
        }

        public String getExternalPunchId() {
            return externalPunchId;
        }

        public void setExternalPunchId(String externalPunchId) {
            this.externalPunchId = externalPunchId;
        }

        public String getPunchType() {
            return punchType;
        }

        public void setPunchType(String punchType) {
            this.punchType = punchType;
        }

        public OffsetDateTime getPunchedAt() {
            return punchedAt;
        }

        public void setPunchedAt(OffsetDateTime punchedAt) {
            this.punchedAt = punchedAt;
        }
    }
}
