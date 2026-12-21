
package com.attendence.service;

import com.attendence.entity.AttendanceDay;
import com.attendence.entity.Punch;
import com.attendence.entity.Worker;
import com.attendence.entity.WorkerShiftAssignment;

import com.attendence.repository.AttendanceDayRepository;
import com.attendence.repository.PunchRepository;
import com.attendence.repository.WorkerRepository;
import com.attendence.repository.WageRateRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
public class AttendanceDayService {

    private static final ZoneId ZONE =
            ZoneId.of("Asia/Kolkata");

    private static final int MAX_CONTINUOUS_HOURS = 24;

    private final AttendanceDayRepository attendanceDayRepository;
    private final PunchRepository punchRepository;
    private final WorkerRepository workerRepository;
    private final AttendanceCalculationService calculationService;
    private final WageRateRepository wageRateRepository;
    private final WorkerShiftAssignmentService shiftAssignmentService;

    public AttendanceDayService(
            AttendanceDayRepository attendanceDayRepository,
            PunchRepository punchRepository,
            WorkerRepository workerRepository,
            AttendanceCalculationService calculationService,
            WageRateRepository wageRateRepository,
            WorkerShiftAssignmentService shiftAssignmentService) {

        this.attendanceDayRepository = attendanceDayRepository;
        this.punchRepository = punchRepository;
        this.workerRepository = workerRepository;
        this.calculationService = calculationService;
        this.wageRateRepository = wageRateRepository;
        this.shiftAssignmentService = shiftAssignmentService;
    }

    @Transactional
    public AttendanceDay calculateAttendance(
            Long workerId,
            LocalDate attendanceDate) {

        Worker worker = workerRepository.findById(workerId)
                .orElseThrow(() ->
                        new RuntimeException("Worker not found"));

        AttendanceDay attendance =
                attendanceDayRepository
                        .findByWorkerIdAndAttendanceDate(
                                workerId,
                                attendanceDate)
                        .orElseGet(AttendanceDay::new);

        if (Boolean.TRUE.equals(attendance.getFinalized())) {
            throw new IllegalStateException(
                    "Finalized attendance cannot be modified");
        }

        WorkerShiftAssignment assignment =
                shiftAssignmentService.getShiftForWorker(
                        workerId,
                        attendanceDate);

        String shiftType = assignment.getShiftType();

        LocalTime shiftStartTime;

        if ("GENERAL".equals(shiftType)) {
            shiftStartTime = LocalTime.of(9, 0);
        } else if ("NIGHT".equals(shiftType)) {
            shiftStartTime = LocalTime.of(21, 0);
        } else {
            throw new IllegalStateException(
                    "Unsupported shift type: " + shiftType);
        }

        OffsetDateTime scheduledStart =
                attendanceDate
                        .atTime(shiftStartTime)
                        .atZone(ZONE)
                        .toOffsetDateTime();

        OffsetDateTime searchStart =
                attendanceDate
                        .atStartOfDay(ZONE)
                        .toOffsetDateTime();

        OffsetDateTime searchEnd =
                attendanceDate
                        .plusDays(2)
                        .atStartOfDay(ZONE)
                        .toOffsetDateTime();

        List<Punch> punches =
                punchRepository.findWorkerPunchesInTimeRange(
                        workerId,
                        searchStart,
                        searchEnd);

        Punch firstInPunch = null;

        for (Punch punch : punches) {

            if ("IN".equals(punch.getPunchType())
                    && punch.getPunchedAt()
                            .toLocalDate()
                            .equals(attendanceDate)) {

                firstInPunch = punch;
                break;
            }
        }

        if (firstInPunch == null) {
            throw new IllegalStateException(
                    "No IN punch found for attendance date");
        }

        OffsetDateTime rawFirstIn =
                firstInPunch.getPunchedAt();

        boolean late = false;

        OffsetDateTime effectiveIn;

        OffsetDateTime graceEnd =
                scheduledStart.plusMinutes(15);

        if (rawFirstIn.isBefore(scheduledStart)
                || !rawFirstIn.isAfter(graceEnd)) {

            effectiveIn = scheduledStart;

        } else {

            effectiveIn = rawFirstIn;
            late = true;
        }

        OffsetDateTime continuousShiftEnd =
                rawFirstIn.plusHours(MAX_CONTINUOUS_HOURS);

        OffsetDateTime punchLimit =
                continuousShiftEnd;

        boolean expectingOut = true;
        boolean validCycles = true;

        OffsetDateTime finalOut = null;

        boolean firstPunchFound = false;

        for (Punch punch : punches) {

            OffsetDateTime punchedAt =
                    punch.getPunchedAt();

            if (punchedAt.isBefore(rawFirstIn)) {
                continue;
            }

            if (!punchedAt.isBefore(punchLimit)) {
                break;
            }

            if (!firstPunchFound) {

                if (punch.getId().equals(firstInPunch.getId())) {
                    firstPunchFound = true;
                }

                continue;
            }

            String type = punch.getPunchType();

            if (expectingOut) {

                if (!"OUT".equals(type)) {
                    validCycles = false;
                    break;
                }

                finalOut = punchedAt;
                expectingOut = false;

            } else {

                if (!"IN".equals(type)) {
                    validCycles = false;
                    break;
                }

                expectingOut = true;
            }
        }

        if (!validCycles || expectingOut || finalOut == null) {

            return saveIncompleteAttendance(
                    attendance,
                    worker,
                    attendanceDate,
                    late
            );
        }

        if (!finalOut.isAfter(effectiveIn)) {

            return saveIncompleteAttendance(
                    attendance,
                    worker,
                    attendanceDate,
                    late
            );
        }

        int payableMinutes =
                calculationService.calculateSpanPayableMinutes(
                        effectiveIn,
                        finalOut);

        int overtimeMinutes =
                calculationService.calculateOvertimeForSpan(
                        payableMinutes);

        String status =
                calculationService.calculateAttendanceStatus(
                        payableMinutes);

        BigDecimal dailyRate =
                wageRateRepository
                        .findTopBySkillLevelAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
                                worker.getSkillLevel(),
                                attendanceDate)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Wage rate not found for worker"))
                        .getDailyRate();

        BigDecimal baseAmount =
                calculationService.calculateBaseAmountForPayableMinutes(
                        dailyRate,
                        payableMinutes);

        BigDecimal overtimeAmount =
                calculationService.calculateOvertimeAmount(
                        dailyRate,
                        overtimeMinutes);

        BigDecimal totalAmount =
                calculationService.calculateTotalAmount(
                        baseAmount,
                        overtimeAmount);

        attendance.setWorker(worker);
        attendance.setAttendanceDate(attendanceDate);
        attendance.setStatus(status);
        attendance.setLate(late);
        attendance.setPayableMinutes(payableMinutes);
        attendance.setOvertimeMinutes(overtimeMinutes);
        attendance.setDailyRate(dailyRate);
        attendance.setBaseAmount(baseAmount);
        attendance.setOvertimeAmount(overtimeAmount);
        attendance.setTotalAmount(totalAmount);
        attendance.setFinalized(false);

        return attendanceDayRepository.save(attendance);
    }

    private AttendanceDay saveIncompleteAttendance(
            AttendanceDay attendance,
            Worker worker,
            LocalDate attendanceDate,
            boolean late) {

        attendance.setWorker(worker);
        attendance.setAttendanceDate(attendanceDate);
        attendance.setStatus("INCOMPLETE");
        attendance.setLate(late);
        attendance.setPayableMinutes(0);
        attendance.setOvertimeMinutes(0);
        attendance.setDailyRate(BigDecimal.ZERO);
        attendance.setBaseAmount(BigDecimal.ZERO);
        attendance.setOvertimeAmount(BigDecimal.ZERO);
        attendance.setTotalAmount(BigDecimal.ZERO);
        attendance.setFinalized(false);

        return attendanceDayRepository.save(attendance);
    }

    @Transactional(readOnly = true)
    public List<AttendanceDay> getAllAttendance() {
        return attendanceDayRepository.findAllWithWorker();
    }

    @Transactional(readOnly = true)
    public List<AttendanceDay> getWorkerAttendance(Long workerId) {
        return attendanceDayRepository.findByWorkerIdWithWorker(workerId);
    }
}
