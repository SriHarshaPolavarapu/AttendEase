
package com.attendence.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.*;

class AttendanceCalculationServiceTest {

    private final AttendanceCalculationService service =
            new AttendanceCalculationService();

    @Test
    void shouldCalculateEightHoursAfterBreak() {

        OffsetDateTime in = OffsetDateTime.parse(
                "2026-12-18T09:00:00+05:30");

        OffsetDateTime out = OffsetDateTime.parse(
                "2026-12-18T18:00:00+05:30");

        assertEquals(480,
                service.calculatePayableMinutes(in, out));
    }

    @Test
    void shouldCalculateHalfDay() {

        OffsetDateTime in = OffsetDateTime.parse(
                "2026-12-18T09:00:00+05:30");

        OffsetDateTime out = OffsetDateTime.parse(
                "2026-12-18T14:00:00+05:30");

        int minutes = service.calculatePayableMinutes(in, out);

        assertEquals(240, minutes);

        assertEquals("HALF_DAY",
                service.calculateAttendanceStatus(minutes));
    }

    @Test
    void shouldCalculateAbsent() {

        assertEquals(
                "ABSENT",
                service.calculateAttendanceStatus(180)
        );
    }

    @Test
    void shouldCalculateOvertime() {

        assertEquals(
                60,
                service.calculateOvertimeMinutes(540)
        );
    }

    @Test
    void shouldCapOvertimeAtFourHours() {

        assertEquals(
                240,
                service.calculateOvertimeMinutes(900)
        );
    }

    @Test
    void shouldCalculateFullDayWage() {

        BigDecimal amount = service.calculateBaseAmount(
                new BigDecimal("800"),
                "FULL_DAY"
        );

        assertEquals(new BigDecimal("800.00"), amount);
    }

    @Test
    void shouldCalculateHalfDayWage() {

        BigDecimal amount = service.calculateBaseAmount(
                new BigDecimal("650"),
                "HALF_DAY"
        );

        assertEquals(new BigDecimal("325.00"), amount);
    }

    @Test
    void shouldCalculateOvertimeWage() {

        BigDecimal amount = service.calculateOvertimeAmount(
                new BigDecimal("800"),
                60
        );

        assertEquals(new BigDecimal("200.00"), amount);
    }

    @Test
    void shouldCalculateTotalWage() {

        BigDecimal total = service.calculateTotalAmount(
                new BigDecimal("800.00"),
                new BigDecimal("200.00")
        );

        assertEquals(new BigDecimal("1000.00"), total);
    }

    @Test
    void shouldRejectInvalidTime() {

        OffsetDateTime in = OffsetDateTime.parse(
                "2026-12-18T18:00:00+05:30");

        OffsetDateTime out = OffsetDateTime.parse(
                "2026-12-18T09:00:00+05:30");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.calculatePayableMinutes(in, out)
        );
    }
    @Test
void shouldCalculateExactlyFourHoursAsHalfDay() {

    OffsetDateTime in = OffsetDateTime.parse(
            "2026-12-18T09:00:00+05:30");

    OffsetDateTime out = OffsetDateTime.parse(
            "2026-12-18T14:00:00+05:30");

    int minutes = service.calculatePayableMinutes(in, out);

    assertEquals(240, minutes);

    assertEquals(
            "HALF_DAY",
            service.calculateAttendanceStatus(minutes)
    );
}
@Test
void shouldCalculateBelowFourHoursAsAbsent() {

    OffsetDateTime in = OffsetDateTime.parse(
            "2026-12-18T09:00:00+05:30");

    OffsetDateTime out = OffsetDateTime.parse(
            "2026-12-18T12:59:00+05:30");

    int minutes = service.calculatePayableMinutes(in, out);

    assertEquals(225, minutes);

    assertEquals(
            "ABSENT",
            service.calculateAttendanceStatus(minutes)
    );
}
@Test
void shouldRoundOvertimeDownToThirtyMinuteBlocks() {

    assertEquals(0, service.calculateOvertimeMinutes(509));

    assertEquals(30, service.calculateOvertimeMinutes(539));

    assertEquals(60, service.calculateOvertimeMinutes(540));

    assertEquals(60, service.calculateOvertimeMinutes(569));
}
@Test
void shouldDeductOnlyOneBreakForExactlyFourteenHourSpan() {

    OffsetDateTime in = OffsetDateTime.parse(
            "2026-12-18T06:00:00+05:30");

    OffsetDateTime out = OffsetDateTime.parse(
            "2026-12-18T20:00:00+05:30");

    assertEquals(
            780,
            service.calculateSpanPayableMinutes(in, out)
    );
}
@Test
void shouldDeductTwoBreaksForMoreThanFourteenHourSpan() {

    OffsetDateTime in = OffsetDateTime.parse(
            "2026-12-18T06:00:00+05:30");

    OffsetDateTime out = OffsetDateTime.parse(
            "2026-12-18T20:01:00+05:30");

    assertEquals(
            720,
            service.calculateSpanPayableMinutes(in, out)
    );
}
@Test
void shouldCalculateDoubleDayBaseAmountAtSixteenHours() {
    AttendanceCalculationService service =
            new AttendanceCalculationService();

    BigDecimal dailyRate = new BigDecimal("800.00");

    BigDecimal result =
            service.calculateBaseAmountForPayableMinutes(
                    dailyRate, 960
            );

    assertEquals(new BigDecimal("1600.00"), result);
}
@Test
void shouldCalculateExtendedOvertimeOnlyAboveSixteenHours() {
    AttendanceCalculationService service =
            new AttendanceCalculationService();

    assertEquals(0, service.calculateOvertimeForSpan(960));
    assertEquals(30, service.calculateOvertimeForSpan(990));
    assertEquals(60, service.calculateOvertimeForSpan(1020));
}
}
