
package com.attendence.dto;

import com.attendence.entity.PaysheetItem;
import java.math.BigDecimal;

public class PaysheetItemResponse {

    private Long id;
    private Long attendanceDayId;
    private String workerName;
    private BigDecimal dailyRate;
    private BigDecimal baseAmount;
    private BigDecimal overtimeAmount;
    private BigDecimal adjustmentAmount;
    private BigDecimal totalAmount;

    public PaysheetItemResponse(PaysheetItem item) {
        this.id = item.getId();
        this.attendanceDayId = item.getAttendanceDay().getId();
        this.workerName = item.getWorkerNameSnapshot();
        this.dailyRate = item.getDailyRateSnapshot();
        this.baseAmount = item.getBaseAmount();
        this.overtimeAmount = item.getOvertimeAmount();
        this.adjustmentAmount = item.getAdjustmentAmount();
        this.totalAmount = item.getTotalAmount();
    }

    public Long getId() {
        return id;
    }

    public Long getAttendanceDayId() {
        return attendanceDayId;
    }

    public String getWorkerName() {
        return workerName;
    }

    public BigDecimal getDailyRate() {
        return dailyRate;
    }

    public BigDecimal getBaseAmount() {
        return baseAmount;
    }

    public BigDecimal getOvertimeAmount() {
        return overtimeAmount;
    }

    public BigDecimal getAdjustmentAmount() {
        return adjustmentAmount;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }
}
