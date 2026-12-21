
package com.attendence.dto;

import com.attendence.entity.Adjustment;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class AdjustmentResponse {

    private Long id;
    private Long contractorId;
    private String contractorName;
    private Long workerId;
    private String workerName;
    private String adjustmentType;
    private String status;
    private BigDecimal amount;
    private String reason;
    private OffsetDateTime createdAt;
    private OffsetDateTime appliedAt;
    private OffsetDateTime cancelledAt;
    private String cancelledBy;
    private String cancellationReason;
    private Long targetPaysheetId;

    public AdjustmentResponse(Adjustment adjustment) {
        this.id = adjustment.getId();

        if (adjustment.getContractor() != null) {
            this.contractorId = adjustment.getContractor().getId();
            this.contractorName = adjustment.getContractor().getName();
        }

        if (adjustment.getWorker() != null) {
            this.workerId = adjustment.getWorker().getId();
            this.workerName = adjustment.getWorker().getFullName();
        }

        this.adjustmentType = adjustment.getAdjustmentType();
        this.status = adjustment.getStatus();
        this.amount = adjustment.getAmount();
        this.reason = adjustment.getReason();
        this.createdAt = adjustment.getCreatedAt();
        this.appliedAt = adjustment.getAppliedAt();
        this.cancelledAt = adjustment.getCancelledAt();
        this.cancelledBy = adjustment.getCancelledBy();
        this.cancellationReason = adjustment.getCancellationReason();

        if (adjustment.getTargetPaysheet() != null) {
            this.targetPaysheetId =
                    adjustment.getTargetPaysheet().getId();
        }
    }

    public Long getId() { return id; }
    public Long getContractorId() { return contractorId; }
    public String getContractorName() { return contractorName; }
    public Long getWorkerId() { return workerId; }
    public String getWorkerName() { return workerName; }
    public String getAdjustmentType() { return adjustmentType; }
    public String getStatus() { return status; }
    public BigDecimal getAmount() { return amount; }
    public String getReason() { return reason; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getAppliedAt() { return appliedAt; }
    public OffsetDateTime getCancelledAt() { return cancelledAt; }
    public String getCancelledBy() { return cancelledBy; }
    public String getCancellationReason() { return cancellationReason; }
    public Long getTargetPaysheetId() { return targetPaysheetId; }
}
