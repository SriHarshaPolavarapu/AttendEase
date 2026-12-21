
package com.attendence.repository;

import com.attendence.entity.Punch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public interface PunchRepository extends JpaRepository<Punch, Long> {

    @Query("""
            SELECT p
            FROM Punch p
            JOIN FETCH p.worker
            WHERE p.worker.id = :workerId
            ORDER BY p.punchedAt ASC
            """)
    List<Punch> findByWorkerIdOrderByPunchedAtAsc(
            @Param("workerId") Long workerId
    );

    @Query("""
            SELECT p
            FROM Punch p
            JOIN FETCH p.worker
            ORDER BY p.punchedAt DESC
            """)
    List<Punch> findAllByOrderByPunchedAtDesc();

    @Query("""
            SELECT p
            FROM Punch p
            JOIN FETCH p.worker
            WHERE p.worker.id = :workerId
              AND p.punchedAt >= :startTime
              AND p.punchedAt < :endTime
            ORDER BY p.punchedAt ASC
            """)
    List<Punch> findWorkerPunchesInTimeRange(
            @Param("workerId") Long workerId,
            @Param("startTime") OffsetDateTime startTime,
            @Param("endTime") OffsetDateTime endTime
    );

    boolean existsByExternalPunchId(String externalPunchId);

    boolean existsByWorkerIdAndPunchTypeAndPunchedAtBetween(
            Long workerId,
            String punchType,
            OffsetDateTime startTime,
            OffsetDateTime endTime
    );
}
