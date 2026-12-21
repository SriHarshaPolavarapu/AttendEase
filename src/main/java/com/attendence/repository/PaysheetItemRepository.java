package com.attendence.repository;

import com.attendence.entity.PaysheetItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaysheetItemRepository
        extends JpaRepository<PaysheetItem, Long> {

    List<PaysheetItem> findByPaysheetId(Long paysheetId);

    boolean existsByAttendanceDayId(Long attendanceDayId);

    void deleteByPaysheetId(Long paysheetId);
}
