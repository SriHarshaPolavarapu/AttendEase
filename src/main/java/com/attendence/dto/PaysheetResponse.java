
package com.attendence.dto;

import com.attendence.entity.Paysheet;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public class PaysheetResponse {

    private Long id;
    private Long contractorId;
    private String contractorName;
    private LocalDate attendanceDate;
    private String status;
    private BigDecimal totalAmount;
    private OffsetDateTime approvedAt;
    private OffsetDateTime paidAt;
    private String approvedBy;
    private String paidBy;
    private Long version;
    private OffsetDateTime createdAt;

    public PaysheetResponse(Paysheet paysheet) {
        this.id = paysheet.getId();
        this.contractorId = paysheet.getContractor().getId();
        this.contractorName = paysheet.getContractor().getName();
        this.attendanceDate = paysheet.getAttendanceDate();
        this.status = paysheet.getStatus();
        this.totalAmount = paysheet.getTotalAmount();
        this.approvedAt = paysheet.getApprovedAt();
        this.paidAt = paysheet.getPaidAt();
        this.approvedBy = paysheet.getApprovedBy();
        this.paidBy = paysheet.getPaidBy();
        this.version = paysheet.getVersion();
        this.createdAt = paysheet.getCreatedAt();
    }

    public Long getId() { return id; }
    public Long getContractorId() { return contractorId; }
    public String getContractorName() { return contractorName; }
    public LocalDate getAttendanceDate() { return attendanceDate; }
    public String getStatus() { return status; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public OffsetDateTime getApprovedAt() { return approvedAt; }
    public OffsetDateTime getPaidAt() { return paidAt; }
    public String getApprovedBy() { return approvedBy; }
    public String getPaidBy() { return paidBy; }
    public Long getVersion() { return version; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
