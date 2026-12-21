
package com.attendence.repository;

import com.attendence.entity.AttendanceDay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceDayRepository
        extends JpaRepository<AttendanceDay, Long> {

    Optional<AttendanceDay> findByWorkerIdAndAttendanceDate(
            Long workerId,
            LocalDate attendanceDate
    );

    @Query("SELECT a FROM AttendanceDay a JOIN FETCH a.worker")
    List<AttendanceDay> findAllWithWorker();

    @Query("SELECT a FROM AttendanceDay a JOIN FETCH a.worker WHERE a.worker.id = :workerId")
    List<AttendanceDay> findByWorkerIdWithWorker(
            @Param("workerId") Long workerId
    );

    List<AttendanceDay> findByAttendanceDate(LocalDate attendanceDate);

    List<AttendanceDay> findByWorkerContractorIdAndAttendanceDate(
            Long contractorId,
            LocalDate attendanceDate
    );
}
