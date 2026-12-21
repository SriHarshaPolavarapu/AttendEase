
package com.attendence.repository;

import com.attendence.entity.ImportBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ImportBatchRepository
        extends JpaRepository<ImportBatch, Long> {

    Optional<ImportBatch> findByFileSha256(String fileSha256);

    boolean existsByFileSha256(String fileSha256);
}
