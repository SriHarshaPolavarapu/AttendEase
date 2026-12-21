
package com.attendence.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(
    name = "paysheets",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "paysheets_contractor_id_attendance_date_key",
            columnNames = {"contractor_id", "attendance_date"}
        )
    }
)
public class Paysheet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contractor_id", nullable = false)
    private Contractor contractor;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;

    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @Column(name = "total_amount", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "approved_at")
    private OffsetDateTime approvedAt;

    @Column(name = "paid_at")
    private OffsetDateTime paidAt;

    @Column(name = "approved_by")
    private String approvedBy;

    @Column(name = "paid_by")
    private String paidBy;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
    }

    public Long getId() { return id; }

    public Contractor getContractor() { return contractor; }

    public void setContractor(Contractor contractor) {
        this.contractor = contractor;
    }

    public LocalDate getAttendanceDate() { return attendanceDate; }

    public void setAttendanceDate(LocalDate attendanceDate) {
        this.attendanceDate = attendanceDate;
    }

    public String getStatus() { return status; }

    public void setStatus(String status) {
        this.status = status;
    }

    public BigDecimal getTotalAmount() { return totalAmount; }

    public void setTotalAmount(BigDecimal totalAmount) {

        if (!"DRAFT".equals(this.status)) {
            throw new IllegalStateException(
                "Paysheet amount cannot be modified after approval"
            );
        }

        if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                "Paysheet amount cannot be null or negative"
            );
        }

        this.totalAmount = totalAmount;
    }

    public OffsetDateTime getApprovedAt() { return approvedAt; }

    public void setApprovedAt(OffsetDateTime approvedAt) {
        this.approvedAt = approvedAt;
    }

    public OffsetDateTime getPaidAt() { return paidAt; }

    public void setPaidAt(OffsetDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public String getApprovedBy() { return approvedBy; }

    public void setApprovedBy(String approvedBy) {
        this.approvedBy = approvedBy;
    }

    public String getPaidBy() { return paidBy; }

    public void setPaidBy(String paidBy) {
        this.paidBy = paidBy;
    }

    public Long getVersion() { return version; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
}
