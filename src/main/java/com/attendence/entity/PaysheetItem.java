
package com.attendence.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "paysheet_items")
public class PaysheetItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "paysheet_id", nullable = false)
    private Paysheet paysheet;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attendance_day_id", nullable = false,
            unique = true)
    private AttendanceDay attendanceDay;

    @Column(name = "worker_name_snapshot", nullable = false)
    private String workerNameSnapshot;

    @Column(name = "daily_rate_snapshot", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal dailyRateSnapshot;

    @Column(name = "base_amount", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal baseAmount;

    @Column(name = "overtime_amount", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal overtimeAmount;

    @Column(name = "adjustment_amount", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal adjustmentAmount;

    @Column(name = "total_amount", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal totalAmount;

    public PaysheetItem() {
    }

    private void checkDraft() {
        if (paysheet != null &&
                !"DRAFT".equals(paysheet.getStatus())) {
            throw new IllegalStateException(
                "Paysheet item cannot be modified after approval"
            );
        }
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null) {
            throw new IllegalArgumentException(
                "Amount cannot be null"
            );
        }
    }

    public Long getId() { return id; }

    public Paysheet getPaysheet() { return paysheet; }

    public void setPaysheet(Paysheet paysheet) {
        this.paysheet = paysheet;
    }

    public AttendanceDay getAttendanceDay() { return attendanceDay; }

    public void setAttendanceDay(AttendanceDay attendanceDay) {
        checkDraft();
        this.attendanceDay = attendanceDay;
    }

    public String getWorkerNameSnapshot() {
        return workerNameSnapshot;
    }

    public void setWorkerNameSnapshot(String workerNameSnapshot) {
        checkDraft();
        this.workerNameSnapshot = workerNameSnapshot;
    }

    public BigDecimal getDailyRateSnapshot() {
        return dailyRateSnapshot;
    }

    public void setDailyRateSnapshot(BigDecimal dailyRateSnapshot) {
        checkDraft();
        validateAmount(dailyRateSnapshot);
        this.dailyRateSnapshot = dailyRateSnapshot;
    }

    public BigDecimal getBaseAmount() { return baseAmount; }

    public void setBaseAmount(BigDecimal baseAmount) {
        checkDraft();
        validateAmount(baseAmount);
        this.baseAmount = baseAmount;
    }

    public BigDecimal getOvertimeAmount() { return overtimeAmount; }

    public void setOvertimeAmount(BigDecimal overtimeAmount) {
        checkDraft();
        validateAmount(overtimeAmount);
        this.overtimeAmount = overtimeAmount;
    }

    public BigDecimal getAdjustmentAmount() {
        return adjustmentAmount;
    }

    public void setAdjustmentAmount(BigDecimal adjustmentAmount) {
        checkDraft();
        validateAmount(adjustmentAmount);
        this.adjustmentAmount = adjustmentAmount;
    }

    public BigDecimal getTotalAmount() { return totalAmount; }

    public void setTotalAmount(BigDecimal totalAmount) {
        checkDraft();
        validateAmount(totalAmount);
        this.totalAmount = totalAmount;
    }
}
