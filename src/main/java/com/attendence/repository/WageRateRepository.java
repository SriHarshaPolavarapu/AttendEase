
package com.attendence.repository;

import com.attendence.entity.WageRate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface WageRateRepository
        extends JpaRepository<WageRate, Long> {

    Optional<WageRate>
    findTopBySkillLevelAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
            String skillLevel,
            LocalDate attendanceDate
    );
}
