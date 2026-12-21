
package com.attendence.repository;

import com.attendence.entity.Adjustment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AdjustmentRepository
        extends JpaRepository<Adjustment, Long> {

    List<Adjustment> findByContractorIdAndAppliedAtIsNull(
            Long contractorId);

    List<Adjustment> findByContractorIdAndStatus(
            Long contractorId, String status);

    List<Adjustment> findByContractorIdAndStatusAndTargetPaysheetIsNull(
            Long contractorId, String status);

    List<Adjustment> findByTargetPaysheetId(Long paysheetId);

    List<Adjustment> findByContractorId(Long contractorId);

    List<Adjustment> findByStatus(String status);
}
