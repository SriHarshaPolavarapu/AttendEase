package com.attendence.dto;

import java.time.OffsetDateTime;

public class PunchResponse {

    private Long id;
    private String externalPunchId;
    private Long workerId;
    private String workerName;
    private String workerCode;
    private String punchType;
    private OffsetDateTime punchedAt;
    private OffsetDateTime receivedAt;
    private Long importBatchId;

    public PunchResponse(
            Long id,
            String externalPunchId,
            Long workerId,
            String workerName,
            String workerCode,
            String punchType,
            OffsetDateTime punchedAt,
            OffsetDateTime receivedAt,
            Long importBatchId
    ) {
        this.id = id;
        this.externalPunchId = externalPunchId;
        this.workerId = workerId;
        this.workerName = workerName;
        this.workerCode = workerCode;
        this.punchType = punchType;
        this.punchedAt = punchedAt;
        this.receivedAt = receivedAt;
        this.importBatchId = importBatchId;
    }

    public Long getId() { return id; }
    public String getExternalPunchId() { return externalPunchId; }
    public Long getWorkerId() { return workerId; }
    public String getWorkerName() { return workerName; }
    public String getWorkerCode() { return workerCode; }
    public String getPunchType() { return punchType; }
    public OffsetDateTime getPunchedAt() { return punchedAt; }
    public OffsetDateTime getReceivedAt() { return receivedAt; }
    public Long getImportBatchId() { return importBatchId; }
}