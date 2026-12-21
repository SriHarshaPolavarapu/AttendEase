
package com.attendence.repository;

import com.attendence.entity.WorkerShiftAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface WorkerShiftAssignmentRepository
        extends JpaRepository<WorkerShiftAssignment, Long> {

    @Query("""
            SELECT s
            FROM WorkerShiftAssignment s
            WHERE s.worker.id = :workerId
              AND s.effectiveFrom <= :attendanceDate
              AND (s.effectiveTo IS NULL
                   OR s.effectiveTo >= :attendanceDate)
            ORDER BY s.effectiveFrom DESC
            """)
    List<WorkerShiftAssignment> findApplicableShift(
            @Param("workerId") Long workerId,
            @Param("attendanceDate") LocalDate attendanceDate
    );
}
