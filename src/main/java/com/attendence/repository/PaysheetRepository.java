
package com.attendence.repository;

import com.attendence.entity.Paysheet;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaysheetRepository
        extends JpaRepository<Paysheet, Long> {

    Optional<Paysheet> findByContractorIdAndAttendanceDate(
            Long contractorId,
            LocalDate attendanceDate
    );

    List<Paysheet> findByContractorId(Long contractorId);

    List<Paysheet> findByAttendanceDate(LocalDate attendanceDate);

    List<Paysheet> findByStatus(String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Paysheet p WHERE p.id = :id")
    Optional<Paysheet> findByIdForUpdate(
            @Param("id") Long id
    );
}
