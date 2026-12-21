
package com.attendence.controller;

import com.attendence.entity.AttendanceDay;
import com.attendence.service.AttendanceDayService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/attendance")
@CrossOrigin(origins = "http://localhost:5173")
public class AttendanceDayController {

    private final AttendanceDayService attendanceDayService;

    public AttendanceDayController(
            AttendanceDayService attendanceDayService) {
        this.attendanceDayService = attendanceDayService;
    }

    private Map<String, Object> toResponse(AttendanceDay attendance) {
        return Map.of(
            "id", attendance.getId(),
            "workerId", attendance.getWorker().getId(),
            "workerName", attendance.getWorker().getFullName(),
            "attendanceDate", attendance.getAttendanceDate(),
            "status", attendance.getStatus(),
            "late", attendance.getLate(),
            "payableMinutes", attendance.getPayableMinutes(),
            "overtimeMinutes", attendance.getOvertimeMinutes(),
            "totalAmount", attendance.getTotalAmount(),
            "finalized", attendance.getFinalized()
        );
    }

    @PostMapping("/calculate")
    public Map<String, Object> calculateAttendance(
            @RequestParam Long workerId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate attendanceDate) {

        return toResponse(
            attendanceDayService.calculateAttendance(
                workerId, attendanceDate
            )
        );
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAllAttendance() {
        return attendanceDayService.getAllAttendance()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/worker/{workerId}")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getWorkerAttendance(
            @PathVariable Long workerId) {

        return attendanceDayService.getWorkerAttendance(workerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }
}
