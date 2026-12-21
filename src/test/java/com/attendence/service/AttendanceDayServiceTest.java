
package com.attendence.service;

import com.attendence.entity.AttendanceDay;
import com.attendence.entity.Punch;
import com.attendence.entity.WageRate;
import com.attendence.entity.Worker;
import com.attendence.entity.WorkerShiftAssignment;
import com.attendence.repository.AttendanceDayRepository;
import com.attendence.repository.PunchRepository;
import com.attendence.repository.WorkerRepository;
import com.attendence.repository.WageRateRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceDayServiceTest {

    @Mock
    private AttendanceDayRepository attendanceDayRepository;

    @Mock
    private PunchRepository punchRepository;

    @Mock
    private WorkerRepository workerRepository;

    @Mock
    private WageRateRepository wageRateRepository;

    @Mock
    private AttendanceCalculationService calculationService;

    @Mock
    private WorkerShiftAssignmentService shiftAssignmentService;

    @InjectMocks
    private AttendanceDayService attendanceDayService;

    @Test
    void shouldCalculateFullDayAttendanceForGeneralShift() {

        Long workerId = 1L;
        LocalDate attendanceDate = LocalDate.of(2026, 12, 19);

        Worker worker = mock(Worker.class);
        when(worker.getSkillLevel()).thenReturn("SKILLED");
        when(workerRepository.findById(workerId))
                .thenReturn(Optional.of(worker));

        when(attendanceDayRepository
                .findByWorkerIdAndAttendanceDate(workerId, attendanceDate))
                .thenReturn(Optional.empty());

        WorkerShiftAssignment assignment = mock(WorkerShiftAssignment.class);
        when(assignment.getShiftType()).thenReturn("GENERAL");

        when(shiftAssignmentService.getShiftForWorker(workerId, attendanceDate))
                .thenReturn(assignment);

        OffsetDateTime inTime =
                OffsetDateTime.parse("2026-12-19T09:00:00+05:30");

        OffsetDateTime outTime =
                OffsetDateTime.parse("2026-12-19T18:00:00+05:30");

        Punch inPunch = mock(Punch.class);
        when(inPunch.getId()).thenReturn(1L);
        when(inPunch.getPunchType()).thenReturn("IN");
        when(inPunch.getPunchedAt()).thenReturn(inTime);

        Punch outPunch = mock(Punch.class);
        when(outPunch.getPunchType()).thenReturn("OUT");
        when(outPunch.getPunchedAt()).thenReturn(outTime);

        when(punchRepository.findWorkerPunchesInTimeRange(
                eq(workerId), any(OffsetDateTime.class),
                any(OffsetDateTime.class)))
                .thenReturn(List.of(inPunch, outPunch));

        WageRate wageRate = new WageRate();
        wageRate.setDailyRate(new BigDecimal("800.00"));

        when(wageRateRepository
                .findTopBySkillLevelAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
                        "SKILLED", attendanceDate))
                .thenReturn(Optional.of(wageRate));

        when(calculationService.calculateSpanPayableMinutes(inTime, outTime))
                .thenReturn(480);

        when(calculationService.calculateOvertimeForSpan(480))
                .thenReturn(0);

        when(calculationService.calculateAttendanceStatus(480))
                .thenReturn("FULL_DAY");

        when(calculationService.calculateBaseAmountForPayableMinutes(
                new BigDecimal("800.00"), 480))
                .thenReturn(new BigDecimal("800.00"));

        when(calculationService.calculateOvertimeAmount(
                new BigDecimal("800.00"), 0))
                .thenReturn(new BigDecimal("0.00"));

        when(calculationService.calculateTotalAmount(
                new BigDecimal("800.00"), new BigDecimal("0.00")))
                .thenReturn(new BigDecimal("800.00"));

        when(attendanceDayRepository.save(any(AttendanceDay.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AttendanceDay result =
                attendanceDayService.calculateAttendance(workerId, attendanceDate);

        assertEquals("FULL_DAY", result.getStatus());
        assertEquals(480, result.getPayableMinutes());
        assertEquals(0, result.getOvertimeMinutes());
        assertEquals(0, new BigDecimal("800.00")
                .compareTo(result.getDailyRate()));
        assertEquals(0, new BigDecimal("800.00")
                .compareTo(result.getTotalAmount()));
        assertFalse(result.getLate());

        verify(attendanceDayRepository).save(any(AttendanceDay.class));
    }

@Test
void shouldMarkWorkerLateWhenArrivalIsAfterGracePeriod() {

    Long workerId = 1L;
    LocalDate attendanceDate = LocalDate.of(2026, 12, 19);

    Worker worker = mock(Worker.class);
    when(worker.getSkillLevel()).thenReturn("SKILLED");
    when(workerRepository.findById(workerId))
            .thenReturn(Optional.of(worker));

    when(attendanceDayRepository
            .findByWorkerIdAndAttendanceDate(workerId, attendanceDate))
            .thenReturn(Optional.empty());

    WorkerShiftAssignment assignment = mock(WorkerShiftAssignment.class);
    when(assignment.getShiftType()).thenReturn("GENERAL");

    when(shiftAssignmentService.getShiftForWorker(workerId, attendanceDate))
            .thenReturn(assignment);

    OffsetDateTime inTime =
            OffsetDateTime.parse("2026-12-19T09:20:00+05:30");

    OffsetDateTime outTime =
            OffsetDateTime.parse("2026-12-19T18:00:00+05:30");

    Punch inPunch = mock(Punch.class);
    when(inPunch.getId()).thenReturn(10L);
    when(inPunch.getPunchType()).thenReturn("IN");
    when(inPunch.getPunchedAt()).thenReturn(inTime);

    Punch outPunch = mock(Punch.class);
    when(outPunch.getPunchType()).thenReturn("OUT");
    when(outPunch.getPunchedAt()).thenReturn(outTime);

    when(punchRepository.findWorkerPunchesInTimeRange(
            eq(workerId), any(OffsetDateTime.class),
            any(OffsetDateTime.class)))
            .thenReturn(List.of(inPunch, outPunch));

    WageRate wageRate = new WageRate();
    wageRate.setDailyRate(new BigDecimal("800.00"));

    when(wageRateRepository
            .findTopBySkillLevelAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
                    "SKILLED", attendanceDate))
            .thenReturn(Optional.of(wageRate));

    when(calculationService.calculateSpanPayableMinutes(inTime, outTime))
            .thenReturn(465);

    when(calculationService.calculateOvertimeForSpan(465))
            .thenReturn(0);

    when(calculationService.calculateAttendanceStatus(465))
            .thenReturn("HALF_DAY");

    when(calculationService.calculateBaseAmountForPayableMinutes(
            new BigDecimal("800.00"), 465))
            .thenReturn(new BigDecimal("400.00"));

    when(calculationService.calculateOvertimeAmount(
            new BigDecimal("800.00"), 0))
            .thenReturn(new BigDecimal("0.00"));

    when(calculationService.calculateTotalAmount(
            new BigDecimal("400.00"), new BigDecimal("0.00")))
            .thenReturn(new BigDecimal("400.00"));

    when(attendanceDayRepository.save(any(AttendanceDay.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

    AttendanceDay result =
            attendanceDayService.calculateAttendance(workerId, attendanceDate);

    assertTrue(result.getLate());
    assertEquals(465, result.getPayableMinutes());
}

@Test
void shouldNotMarkWorkerLateAtExactlyFifteenMinutesAfterShiftStart() {

    Long workerId = 1L;
    LocalDate attendanceDate = LocalDate.of(2026, 12, 19);

    Worker worker = mock(Worker.class);
    when(worker.getSkillLevel()).thenReturn("SKILLED");
    when(workerRepository.findById(workerId))
            .thenReturn(Optional.of(worker));

    when(attendanceDayRepository
            .findByWorkerIdAndAttendanceDate(workerId, attendanceDate))
            .thenReturn(Optional.empty());

    WorkerShiftAssignment assignment = mock(WorkerShiftAssignment.class);
    when(assignment.getShiftType()).thenReturn("GENERAL");

    when(shiftAssignmentService.getShiftForWorker(workerId, attendanceDate))
            .thenReturn(assignment);

    OffsetDateTime effectiveIn =
            OffsetDateTime.parse("2026-12-19T09:00:00+05:30");

    OffsetDateTime rawIn =
            OffsetDateTime.parse("2026-12-19T09:15:00+05:30");

    OffsetDateTime outTime =
            OffsetDateTime.parse("2026-12-19T18:00:00+05:30");

    Punch inPunch = mock(Punch.class);
    when(inPunch.getId()).thenReturn(20L);
    when(inPunch.getPunchType()).thenReturn("IN");
    when(inPunch.getPunchedAt()).thenReturn(rawIn);

    Punch outPunch = mock(Punch.class);
    when(outPunch.getPunchType()).thenReturn("OUT");
    when(outPunch.getPunchedAt()).thenReturn(outTime);

    when(punchRepository.findWorkerPunchesInTimeRange(
            eq(workerId), any(OffsetDateTime.class),
            any(OffsetDateTime.class)))
            .thenReturn(List.of(inPunch, outPunch));

    WageRate wageRate = new WageRate();
    wageRate.setDailyRate(new BigDecimal("800.00"));

    when(wageRateRepository
            .findTopBySkillLevelAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
                    "SKILLED", attendanceDate))
            .thenReturn(Optional.of(wageRate));

    when(calculationService.calculateSpanPayableMinutes(effectiveIn, outTime))
            .thenReturn(480);

    when(calculationService.calculateOvertimeForSpan(480))
            .thenReturn(0);

    when(calculationService.calculateAttendanceStatus(480))
            .thenReturn("FULL_DAY");

    when(calculationService.calculateBaseAmountForPayableMinutes(
            new BigDecimal("800.00"), 480))
            .thenReturn(new BigDecimal("800.00"));

    when(calculationService.calculateOvertimeAmount(
            new BigDecimal("800.00"), 0))
            .thenReturn(new BigDecimal("0.00"));

    when(calculationService.calculateTotalAmount(
            new BigDecimal("800.00"), new BigDecimal("0.00")))
            .thenReturn(new BigDecimal("800.00"));

    when(attendanceDayRepository.save(any(AttendanceDay.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

    AttendanceDay result =
            attendanceDayService.calculateAttendance(workerId, attendanceDate);

    assertFalse(result.getLate());
    assertEquals(480, result.getPayableMinutes());

    verify(calculationService)
            .calculateSpanPayableMinutes(effectiveIn, outTime);
}

@Test
void shouldClampEarlyArrivalToScheduledShiftStart() {

    Long workerId = 1L;
    LocalDate attendanceDate = LocalDate.of(2026, 12, 19);

    Worker worker = mock(Worker.class);
    when(worker.getSkillLevel()).thenReturn("SKILLED");
    when(workerRepository.findById(workerId))
            .thenReturn(Optional.of(worker));

    when(attendanceDayRepository
            .findByWorkerIdAndAttendanceDate(workerId, attendanceDate))
            .thenReturn(Optional.empty());

    WorkerShiftAssignment assignment = mock(WorkerShiftAssignment.class);
    when(assignment.getShiftType()).thenReturn("GENERAL");

    when(shiftAssignmentService.getShiftForWorker(workerId, attendanceDate))
            .thenReturn(assignment);

    OffsetDateTime effectiveIn =
            OffsetDateTime.parse("2026-12-19T09:00:00+05:30");

    OffsetDateTime rawIn =
            OffsetDateTime.parse("2026-12-19T08:30:00+05:30");

    OffsetDateTime outTime =
            OffsetDateTime.parse("2026-12-19T18:00:00+05:30");

    Punch inPunch = mock(Punch.class);
    when(inPunch.getId()).thenReturn(30L);
    when(inPunch.getPunchType()).thenReturn("IN");
    when(inPunch.getPunchedAt()).thenReturn(rawIn);

    Punch outPunch = mock(Punch.class);
    when(outPunch.getPunchType()).thenReturn("OUT");
    when(outPunch.getPunchedAt()).thenReturn(outTime);

    when(punchRepository.findWorkerPunchesInTimeRange(
            eq(workerId), any(OffsetDateTime.class),
            any(OffsetDateTime.class)))
            .thenReturn(List.of(inPunch, outPunch));

    WageRate wageRate = new WageRate();
    wageRate.setDailyRate(new BigDecimal("800.00"));

    when(wageRateRepository
            .findTopBySkillLevelAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
                    "SKILLED", attendanceDate))
            .thenReturn(Optional.of(wageRate));

    when(calculationService.calculateSpanPayableMinutes(effectiveIn, outTime))
            .thenReturn(480);

    when(calculationService.calculateOvertimeForSpan(480))
            .thenReturn(0);

    when(calculationService.calculateAttendanceStatus(480))
            .thenReturn("FULL_DAY");

    when(calculationService.calculateBaseAmountForPayableMinutes(
            new BigDecimal("800.00"), 480))
            .thenReturn(new BigDecimal("800.00"));

    when(calculationService.calculateOvertimeAmount(
            new BigDecimal("800.00"), 0))
            .thenReturn(new BigDecimal("0.00"));

    when(calculationService.calculateTotalAmount(
            new BigDecimal("800.00"), new BigDecimal("0.00")))
            .thenReturn(new BigDecimal("800.00"));

    when(attendanceDayRepository.save(any(AttendanceDay.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

    AttendanceDay result =
            attendanceDayService.calculateAttendance(workerId, attendanceDate);

    assertFalse(result.getLate());
    assertEquals(480, result.getPayableMinutes());
    assertEquals(0, result.getOvertimeMinutes());

    verify(calculationService)
            .calculateSpanPayableMinutes(effectiveIn, outTime);
}

@Test
void shouldCalculateNightShiftAttendanceUsingPreviousDate() {

    Long workerId = 1L;
    LocalDate attendanceDate = LocalDate.of(2026, 12, 19);

    Worker worker = mock(Worker.class);
    when(worker.getSkillLevel()).thenReturn("SKILLED");
    when(workerRepository.findById(workerId))
            .thenReturn(Optional.of(worker));

    when(attendanceDayRepository
            .findByWorkerIdAndAttendanceDate(workerId, attendanceDate))
            .thenReturn(Optional.empty());

    WorkerShiftAssignment assignment = mock(WorkerShiftAssignment.class);
    when(assignment.getShiftType()).thenReturn("NIGHT");

    when(shiftAssignmentService.getShiftForWorker(workerId, attendanceDate))
            .thenReturn(assignment);

    OffsetDateTime inTime =
            OffsetDateTime.parse("2026-12-19T21:00:00+05:30");

    OffsetDateTime outTime =
            OffsetDateTime.parse("2026-12-20T06:00:00+05:30");

    Punch inPunch = mock(Punch.class);
    when(inPunch.getId()).thenReturn(40L);
    when(inPunch.getPunchType()).thenReturn("IN");
    when(inPunch.getPunchedAt()).thenReturn(inTime);

    Punch outPunch = mock(Punch.class);
    when(outPunch.getPunchType()).thenReturn("OUT");
    when(outPunch.getPunchedAt()).thenReturn(outTime);

    when(punchRepository.findWorkerPunchesInTimeRange(
            eq(workerId), any(OffsetDateTime.class),
            any(OffsetDateTime.class)))
            .thenReturn(List.of(inPunch, outPunch));

    WageRate wageRate = new WageRate();
    wageRate.setDailyRate(new BigDecimal("800.00"));

    when(wageRateRepository
            .findTopBySkillLevelAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
                    "SKILLED", attendanceDate))
            .thenReturn(Optional.of(wageRate));

    when(calculationService.calculateSpanPayableMinutes(inTime, outTime))
            .thenReturn(480);

    when(calculationService.calculateOvertimeForSpan(480))
            .thenReturn(0);

    when(calculationService.calculateAttendanceStatus(480))
            .thenReturn("FULL_DAY");

    when(calculationService.calculateBaseAmountForPayableMinutes(
            new BigDecimal("800.00"), 480))
            .thenReturn(new BigDecimal("800.00"));

    when(calculationService.calculateOvertimeAmount(
            new BigDecimal("800.00"), 0))
            .thenReturn(new BigDecimal("0.00"));

    when(calculationService.calculateTotalAmount(
            new BigDecimal("800.00"), new BigDecimal("0.00")))
            .thenReturn(new BigDecimal("800.00"));

    when(attendanceDayRepository.save(any(AttendanceDay.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

    AttendanceDay result =
            attendanceDayService.calculateAttendance(workerId, attendanceDate);

    assertEquals(attendanceDate, result.getAttendanceDate());
    assertEquals("FULL_DAY", result.getStatus());
    assertEquals(480, result.getPayableMinutes());
    assertFalse(result.getLate());

    verify(calculationService)
            .calculateSpanPayableMinutes(inTime, outTime);
}

@Test
void shouldMarkAttendanceIncompleteWhenOutPunchIsMissing() {

    Long workerId = 1L;
    LocalDate attendanceDate = LocalDate.of(2026, 12, 19);

    Worker worker = mock(Worker.class);

    when(workerRepository.findById(workerId))
            .thenReturn(Optional.of(worker));

    when(attendanceDayRepository
            .findByWorkerIdAndAttendanceDate(workerId, attendanceDate))
            .thenReturn(Optional.empty());

    WorkerShiftAssignment assignment = mock(WorkerShiftAssignment.class);
    when(assignment.getShiftType()).thenReturn("GENERAL");

    when(shiftAssignmentService.getShiftForWorker(workerId, attendanceDate))
            .thenReturn(assignment);

    OffsetDateTime inTime =
            OffsetDateTime.parse("2026-12-19T09:00:00+05:30");

    Punch inPunch = mock(Punch.class);
    when(inPunch.getId()).thenReturn(50L);
    when(inPunch.getPunchType()).thenReturn("IN");
    when(inPunch.getPunchedAt()).thenReturn(inTime);

    when(punchRepository.findWorkerPunchesInTimeRange(
            eq(workerId), any(OffsetDateTime.class),
            any(OffsetDateTime.class)))
            .thenReturn(List.of(inPunch));

    when(attendanceDayRepository.save(any(AttendanceDay.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

    AttendanceDay result =
            attendanceDayService.calculateAttendance(workerId, attendanceDate);

    assertEquals("INCOMPLETE", result.getStatus());
    assertEquals(0, result.getPayableMinutes());
    assertEquals(0, result.getOvertimeMinutes());
    assertEquals(0, BigDecimal.ZERO.compareTo(result.getDailyRate()));
    assertEquals(0, BigDecimal.ZERO.compareTo(result.getTotalAmount()));
    assertFalse(result.getFinalized());

    verify(wageRateRepository, never())
            .findTopBySkillLevelAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
                    anyString(), any(LocalDate.class));
}

@Test
void shouldCalculateAttendanceUsingFirstInAndFinalOutAcrossMultipleCycles() {

    Long workerId = 1L;
    LocalDate attendanceDate = LocalDate.of(2026, 12, 19);

    Worker worker = mock(Worker.class);
    when(worker.getSkillLevel()).thenReturn("SKILLED");
    when(workerRepository.findById(workerId))
            .thenReturn(Optional.of(worker));

    when(attendanceDayRepository
            .findByWorkerIdAndAttendanceDate(workerId, attendanceDate))
            .thenReturn(Optional.empty());

    WorkerShiftAssignment assignment = mock(WorkerShiftAssignment.class);
    when(assignment.getShiftType()).thenReturn("GENERAL");

    when(shiftAssignmentService.getShiftForWorker(workerId, attendanceDate))
            .thenReturn(assignment);

    OffsetDateTime firstIn =
            OffsetDateTime.parse("2026-12-19T09:00:00+05:30");
    OffsetDateTime firstOut =
            OffsetDateTime.parse("2026-12-19T12:00:00+05:30");
    OffsetDateTime secondIn =
            OffsetDateTime.parse("2026-12-19T13:00:00+05:30");
    OffsetDateTime finalOut =
            OffsetDateTime.parse("2026-12-19T18:00:00+05:30");

    Punch punch1 = mock(Punch.class);
    when(punch1.getId()).thenReturn(60L);
    when(punch1.getPunchType()).thenReturn("IN");
    when(punch1.getPunchedAt()).thenReturn(firstIn);

    Punch punch2 = mock(Punch.class);
    when(punch2.getPunchType()).thenReturn("OUT");
    when(punch2.getPunchedAt()).thenReturn(firstOut);

    Punch punch3 = mock(Punch.class);
    when(punch3.getPunchType()).thenReturn("IN");
    when(punch3.getPunchedAt()).thenReturn(secondIn);

    Punch punch4 = mock(Punch.class);
    when(punch4.getPunchType()).thenReturn("OUT");
    when(punch4.getPunchedAt()).thenReturn(finalOut);

    when(punchRepository.findWorkerPunchesInTimeRange(
            eq(workerId), any(OffsetDateTime.class),
            any(OffsetDateTime.class)))
            .thenReturn(List.of(punch1, punch2, punch3, punch4));

    WageRate wageRate = new WageRate();
    wageRate.setDailyRate(new BigDecimal("800.00"));

    when(wageRateRepository
            .findTopBySkillLevelAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
                    "SKILLED", attendanceDate))
            .thenReturn(Optional.of(wageRate));

    when(calculationService.calculateSpanPayableMinutes(firstIn, finalOut))
            .thenReturn(480);

    when(calculationService.calculateOvertimeForSpan(480))
            .thenReturn(0);

    when(calculationService.calculateAttendanceStatus(480))
            .thenReturn("FULL_DAY");

    when(calculationService.calculateBaseAmountForPayableMinutes(
            new BigDecimal("800.00"), 480))
            .thenReturn(new BigDecimal("800.00"));

    when(calculationService.calculateOvertimeAmount(
            new BigDecimal("800.00"), 0))
            .thenReturn(new BigDecimal("0.00"));

    when(calculationService.calculateTotalAmount(
            new BigDecimal("800.00"), new BigDecimal("0.00")))
            .thenReturn(new BigDecimal("800.00"));

    when(attendanceDayRepository.save(any(AttendanceDay.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

    AttendanceDay result =
            attendanceDayService.calculateAttendance(workerId, attendanceDate);

    assertEquals("FULL_DAY", result.getStatus());
    assertEquals(480, result.getPayableMinutes());
    assertEquals(0, result.getOvertimeMinutes());

    verify(calculationService)
            .calculateSpanPayableMinutes(firstIn, finalOut);
}

@Test
void shouldMarkAttendanceIncompleteForConsecutiveInPunches() {

    Long workerId = 1L;
    LocalDate attendanceDate = LocalDate.of(2026, 12, 19);

    Worker worker = mock(Worker.class);

    when(workerRepository.findById(workerId))
            .thenReturn(Optional.of(worker));

    when(attendanceDayRepository
            .findByWorkerIdAndAttendanceDate(workerId, attendanceDate))
            .thenReturn(Optional.empty());

    WorkerShiftAssignment assignment = mock(WorkerShiftAssignment.class);
    when(assignment.getShiftType()).thenReturn("GENERAL");

    when(shiftAssignmentService.getShiftForWorker(workerId, attendanceDate))
            .thenReturn(assignment);

    OffsetDateTime firstIn =
            OffsetDateTime.parse("2026-12-19T09:00:00+05:30");
    OffsetDateTime secondIn =
            OffsetDateTime.parse("2026-12-19T12:00:00+05:30");
    OffsetDateTime outTime =
            OffsetDateTime.parse("2026-12-19T18:00:00+05:30");

    Punch punch1 = mock(Punch.class);
    when(punch1.getId()).thenReturn(70L);
    when(punch1.getPunchType()).thenReturn("IN");
    when(punch1.getPunchedAt()).thenReturn(firstIn);

    Punch punch2 = mock(Punch.class);
    when(punch2.getPunchType()).thenReturn("IN");
    when(punch2.getPunchedAt()).thenReturn(secondIn);

    Punch punch3 = mock(Punch.class);

    when(punchRepository.findWorkerPunchesInTimeRange(
            eq(workerId), any(OffsetDateTime.class),
            any(OffsetDateTime.class)))
            .thenReturn(List.of(punch1, punch2, punch3));

    when(attendanceDayRepository.save(any(AttendanceDay.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

    AttendanceDay result =
            attendanceDayService.calculateAttendance(workerId, attendanceDate);

    assertEquals("INCOMPLETE", result.getStatus());
    assertEquals(0, result.getPayableMinutes());
    assertEquals(0, result.getOvertimeMinutes());
    assertEquals(0, BigDecimal.ZERO.compareTo(result.getTotalAmount()));

    verify(wageRateRepository, never())
            .findTopBySkillLevelAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
                    anyString(), any(LocalDate.class));
}
@Test
void shouldMarkAttendanceIncompleteForConsecutiveOutPunches() {

    Long workerId = 1L;
    LocalDate attendanceDate = LocalDate.of(2026, 12, 19);

    Worker worker = mock(Worker.class);

    when(workerRepository.findById(workerId))
            .thenReturn(Optional.of(worker));

    when(attendanceDayRepository
            .findByWorkerIdAndAttendanceDate(workerId, attendanceDate))
            .thenReturn(Optional.empty());

    WorkerShiftAssignment assignment = mock(WorkerShiftAssignment.class);
    when(assignment.getShiftType()).thenReturn("GENERAL");

    when(shiftAssignmentService.getShiftForWorker(workerId, attendanceDate))
            .thenReturn(assignment);

    OffsetDateTime firstIn =
            OffsetDateTime.parse("2026-12-19T09:00:00+05:30");

    OffsetDateTime firstOut =
            OffsetDateTime.parse("2026-12-19T12:00:00+05:30");

    OffsetDateTime secondOut =
            OffsetDateTime.parse("2026-12-19T18:00:00+05:30");

    Punch punch1 = mock(Punch.class);
    when(punch1.getId()).thenReturn(80L);
    when(punch1.getPunchType()).thenReturn("IN");
    when(punch1.getPunchedAt()).thenReturn(firstIn);

    Punch punch2 = mock(Punch.class);
    when(punch2.getPunchType()).thenReturn("OUT");
    when(punch2.getPunchedAt()).thenReturn(firstOut);

    Punch punch3 = mock(Punch.class);
    when(punch3.getPunchType()).thenReturn("OUT");
    when(punch3.getPunchedAt()).thenReturn(secondOut);

    when(punchRepository.findWorkerPunchesInTimeRange(
            eq(workerId), any(OffsetDateTime.class),
            any(OffsetDateTime.class)))
            .thenReturn(List.of(punch1, punch2, punch3));

    when(attendanceDayRepository.save(any(AttendanceDay.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

    AttendanceDay result =
            attendanceDayService.calculateAttendance(workerId, attendanceDate);

    assertEquals("INCOMPLETE", result.getStatus());
    assertEquals(0, result.getPayableMinutes());
    assertEquals(0, result.getOvertimeMinutes());
    assertEquals(0, BigDecimal.ZERO.compareTo(result.getTotalAmount()));

    verify(wageRateRepository, never())
            .findTopBySkillLevelAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
                    anyString(), any(LocalDate.class));
}
}
