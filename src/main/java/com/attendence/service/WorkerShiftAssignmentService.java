
package com.attendence.service;

import com.attendence.entity.WorkerShiftAssignment;
import com.attendence.enums.ShiftType;
import com.attendence.repository.WorkerShiftAssignmentRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class WorkerShiftAssignmentService {

    private final WorkerShiftAssignmentRepository repository;

    public WorkerShiftAssignmentService(
            WorkerShiftAssignmentRepository repository) {
        this.repository = repository;
    }

    public WorkerShiftAssignment getShiftForWorker(
            Long workerId,
            LocalDate attendanceDate) {

        if (workerId == null || attendanceDate == null) {
            throw new IllegalArgumentException(
                    "Worker ID and attendance date are required"
            );
        }

        List<WorkerShiftAssignment> assignments =
                repository.findApplicableShift(
                        workerId,
                        attendanceDate
                );

        if (assignments.isEmpty()) {
            throw new IllegalStateException(
                    "No shift assigned to worker for this date"
            );
        }

        if (assignments.size() > 1) {
            throw new IllegalStateException(
                    "Multiple active shift assignments found for worker"
            );
        }

        WorkerShiftAssignment assignment = assignments.get(0);

        try {
            ShiftType.valueOf(assignment.getShiftType());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalStateException(
                    "Unsupported shift type: " + assignment.getShiftType()
            );
        }

        return assignment;
    }
}
