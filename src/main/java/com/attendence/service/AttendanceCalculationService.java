
package com.attendence.service;

import com.attendence.enums.AttendanceStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.OffsetDateTime;

@Service
public class AttendanceCalculationService {

    private static final int FULL_DAY_MINUTES = 480;
    private static final int DOUBLE_DAY_MINUTES = 960;
    private static final int MAX_OVERTIME_MINUTES = 240;
    private static final int HALF_DAY_MINUTES = 240;

    public int calculatePayableMinutes(
            OffsetDateTime inTime,
            OffsetDateTime outTime) {

        if (inTime == null || outTime == null ||
                !outTime.isAfter(inTime)) {
            throw new IllegalArgumentException("Invalid IN or OUT time");
        }

        long totalMinutes = Duration.between(
                inTime, outTime
        ).toMinutes();

        if (totalMinutes >= 300) {
            totalMinutes -= 60;
        }

        return (int) (totalMinutes / 15) * 15;
    }

    public int calculateSpanPayableMinutes(
            OffsetDateTime firstIn,
            OffsetDateTime finalOut) {

        if (firstIn == null || finalOut == null ||
                !finalOut.isAfter(firstIn)) {
            throw new IllegalArgumentException("Invalid attendance span");
        }

        long originalSpanMinutes = Duration.between(
                firstIn, finalOut
        ).toMinutes();

        long payableMinutes = originalSpanMinutes;

        if (originalSpanMinutes >= 300) {
            payableMinutes -= 60;
        }

        if (originalSpanMinutes > 840) {
            payableMinutes -= 60;
        }

        return (int) (payableMinutes / 15) * 15;
    }

    public int calculateOvertimeMinutes(int payableMinutes) {

        int overtime = Math.max(
                0, payableMinutes - FULL_DAY_MINUTES
        );

        overtime = (overtime / 30) * 30;

        return Math.min(overtime, MAX_OVERTIME_MINUTES);
    }

    public int calculateExtendedOvertimeMinutes(int payableMinutes) {

        int overtime = Math.max(
                0, payableMinutes - DOUBLE_DAY_MINUTES
        );

        overtime = (overtime / 30) * 30;

        return Math.min(overtime, MAX_OVERTIME_MINUTES);
    }

    public int calculateOvertimeForSpan(int payableMinutes) {

        if (payableMinutes >= DOUBLE_DAY_MINUTES) {
            return calculateExtendedOvertimeMinutes(payableMinutes);
        }

        return calculateOvertimeMinutes(payableMinutes);
    }

    // Enum-based attendance status calculation.
    public AttendanceStatus calculateAttendanceStatusEnum(
            int payableMinutes) {

        if (payableMinutes >= FULL_DAY_MINUTES) {
            return AttendanceStatus.FULL_DAY;
        }

        if (payableMinutes >= HALF_DAY_MINUTES) {
            return AttendanceStatus.HALF_DAY;
        }

        return AttendanceStatus.ABSENT;
    }

    // Existing String method retained for compatibility.
    public String calculateAttendanceStatus(int payableMinutes) {
        return calculateAttendanceStatusEnum(payableMinutes).name();
    }

    public BigDecimal calculateBaseAmount(
            BigDecimal dailyRate,
            String status) {

        if (dailyRate == null || status == null) {
            throw new IllegalArgumentException(
                    "Daily rate and status are required"
            );
        }

        if (dailyRate.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Daily rate cannot be negative"
            );
        }

        AttendanceStatus attendanceStatus;

        try {
            attendanceStatus = AttendanceStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Invalid attendance status: " + status
            );
        }

        if (attendanceStatus == AttendanceStatus.FULL_DAY) {
            return dailyRate.setScale(2, RoundingMode.HALF_UP);
        }

        if (attendanceStatus == AttendanceStatus.HALF_DAY) {
            return dailyRate
                    .multiply(new BigDecimal("0.50"))
                    .setScale(2, RoundingMode.HALF_UP);
        }

        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateBaseAmountForPayableMinutes(
            BigDecimal dailyRate,
            int payableMinutes) {

        if (dailyRate == null ||
                dailyRate.compareTo(BigDecimal.ZERO) < 0 ||
                payableMinutes < 0) {
            throw new IllegalArgumentException(
                    "Invalid wage calculation"
            );
        }

        if (payableMinutes >= DOUBLE_DAY_MINUTES) {
            return dailyRate
                    .multiply(new BigDecimal("2"))
                    .setScale(2, RoundingMode.HALF_UP);
        }

        AttendanceStatus status =
                calculateAttendanceStatusEnum(payableMinutes);

        return calculateBaseAmount(dailyRate, status.name());
    }

    public BigDecimal calculateOvertimeAmount(
            BigDecimal dailyRate,
            int overtimeMinutes) {

        if (dailyRate == null ||
                dailyRate.compareTo(BigDecimal.ZERO) < 0 ||
                overtimeMinutes < 0) {
            throw new IllegalArgumentException(
                    "Invalid daily rate or overtime minutes"
            );
        }

        BigDecimal hourlyRate = dailyRate.divide(
                new BigDecimal("8"),
                10,
                RoundingMode.HALF_UP
        );

        return hourlyRate
                .multiply(new BigDecimal("2"))
                .multiply(BigDecimal.valueOf(overtimeMinutes))
                .divide(
                        new BigDecimal("60"),
                        2,
                        RoundingMode.HALF_UP
                );
    }

    public BigDecimal calculateTotalAmount(
            BigDecimal baseAmount,
            BigDecimal overtimeAmount) {

        if (baseAmount == null || overtimeAmount == null) {
            throw new IllegalArgumentException(
                    "Base amount and overtime amount are required"
            );
        }

        return baseAmount
                .add(overtimeAmount)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
