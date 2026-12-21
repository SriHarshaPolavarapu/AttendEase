
package com.attendence.service;

import com.attendence.dto.PaysheetResponse;
import com.attendence.entity.Adjustment;
import com.attendence.entity.AttendanceDay;
import com.attendence.entity.Contractor;
import com.attendence.entity.Paysheet;
import com.attendence.entity.PaysheetItem;
import com.attendence.entity.Worker;

import com.attendence.repository.AdjustmentRepository;
import com.attendence.repository.AttendanceDayRepository;
import com.attendence.repository.ContractorRepository;
import com.attendence.repository.PaysheetItemRepository;
import com.attendence.repository.PaysheetRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaysheetServiceTest {

    @Mock
    private PaysheetRepository paysheetRepository;

    @Mock
    private ContractorRepository contractorRepository;

    @Mock
    private AttendanceDayRepository attendanceDayRepository;

    @Mock
    private PaysheetItemRepository paysheetItemRepository;

    @Mock
    private AdjustmentRepository adjustmentRepository;

    @InjectMocks
    private PaysheetService paysheetService;

    private Paysheet paysheet;

    @BeforeEach
    void setUp() {
        paysheet = new Paysheet();
        paysheet.setStatus("DRAFT");
        paysheet.setTotalAmount(new BigDecimal("800.00"));
    }

    @Test
    void shouldApproveDraftPaysheet() {

        AttendanceDay attendance = new AttendanceDay();

        Contractor contractor = mock(Contractor.class);
        when(contractor.getId()).thenReturn(1L);
        when(contractor.getName()).thenReturn("ABC Contractors");
        paysheet.setContractor(contractor);

        PaysheetItem item = new PaysheetItem();
        item.setAttendanceDay(attendance);

        when(paysheetRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(paysheet));

        when(paysheetItemRepository.findByPaysheetId(1L))
                .thenReturn(List.of(item));

        when(paysheetRepository.save(any(Paysheet.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PaysheetResponse result =
                paysheetService.approvePaysheet(1L, "Admin");

        assertEquals("APPROVED", result.getStatus());
        assertEquals("Admin", result.getApprovedBy());
        assertNotNull(result.getApprovedAt());
        assertEquals(1L, result.getContractorId());
        assertEquals("ABC Contractors", result.getContractorName());
        assertTrue(attendance.getFinalized());
    }

    @Test
    void shouldPayApprovedPaysheet() {

        paysheet.setStatus("APPROVED");

        Contractor contractor = mock(Contractor.class);
        when(contractor.getId()).thenReturn(1L);
        when(contractor.getName()).thenReturn("ABC Contractors");
        paysheet.setContractor(contractor);

        when(paysheetRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(paysheet));

        when(paysheetRepository.save(any(Paysheet.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PaysheetResponse result =
                paysheetService.payPaysheet(1L, "Admin");

        assertEquals("PAID", result.getStatus());
        assertEquals("Admin", result.getPaidBy());
        assertNotNull(result.getPaidAt());
        assertEquals(1L, result.getContractorId());
        assertEquals("ABC Contractors", result.getContractorName());
    }

    @Test
    void shouldRejectDuplicatePayment() {

        paysheet.setStatus("PAID");

        when(paysheetRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(paysheet));

        assertThrows(
                IllegalStateException.class,
                () -> paysheetService.payPaysheet(1L, "Admin")
        );
    }

    @Test
    void shouldRejectBackwardStatusTransition() {

        paysheet.setStatus("PAID");

        when(paysheetRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(paysheet));

        assertThrows(
                IllegalStateException.class,
                () -> paysheetService.approvePaysheet(1L, "Admin")
        );
    }

    @Test
    void shouldAllowAmountModificationInDraft() {

        paysheet.setTotalAmount(new BigDecimal("1000.00"));

        assertEquals(
                new BigDecimal("1000.00"),
                paysheet.getTotalAmount()
        );
    }

    @Test
    void shouldRejectAmountModificationAfterApproval() {

        paysheet.setStatus("APPROVED");

        assertThrows(
                IllegalStateException.class,
                () -> paysheet.setTotalAmount(new BigDecimal("1000.00"))
        );

        assertEquals(
                new BigDecimal("800.00"),
                paysheet.getTotalAmount()
        );
    }

    @Test
    void shouldRejectAmountModificationAfterPayment() {

        paysheet.setStatus("PAID");

        assertThrows(
                IllegalStateException.class,
                () -> paysheet.setTotalAmount(new BigDecimal("1000.00"))
        );

        assertEquals(
                new BigDecimal("800.00"),
                paysheet.getTotalAmount()
        );
    }

    @Test
    void shouldRejectApprovedPaysheetItemModification() {

        PaysheetItem item = new PaysheetItem();
        item.setPaysheet(paysheet);

        item.setBaseAmount(new BigDecimal("800.00"));

        paysheet.setStatus("APPROVED");

        assertThrows(
                IllegalStateException.class,
                () -> item.setBaseAmount(new BigDecimal("1000.00"))
        );

        assertEquals(
                new BigDecimal("800.00"),
                item.getBaseAmount()
        );
    }

    @Test
    void shouldAllowPaysheetItemModificationInDraft() {

        PaysheetItem item = new PaysheetItem();
        item.setPaysheet(paysheet);

        item.setBaseAmount(new BigDecimal("800.00"));
        item.setBaseAmount(new BigDecimal("1000.00"));

        assertEquals(
                new BigDecimal("1000.00"),
                item.getBaseAmount()
        );
    }

    @Test
    void shouldAddPositiveAdjustmentToNewPaysheet() {

        Contractor contractor = mock(Contractor.class);
        Worker worker = mock(Worker.class);
        AttendanceDay attendance = mock(AttendanceDay.class);

        when(contractorRepository.findById(1L))
                .thenReturn(Optional.of(contractor));

        when(paysheetRepository.findByContractorIdAndAttendanceDate(
                1L, LocalDate.of(2026, 12, 18)))
                .thenReturn(Optional.empty());

        when(attendanceDayRepository
                .findByWorkerContractorIdAndAttendanceDate(
                        1L, LocalDate.of(2026, 12, 18)))
                .thenReturn(List.of(attendance));

        when(attendance.getStatus()).thenReturn("FULL_DAY");
        when(attendance.getFinalized()).thenReturn(false);
        when(attendance.getWorker()).thenReturn(worker);
        when(attendance.getId()).thenReturn(10L);
        when(worker.getFullName()).thenReturn("Ravi Kumar");
        when(attendance.getDailyRate())
                .thenReturn(new BigDecimal("500.00"));
        when(attendance.getBaseAmount())
                .thenReturn(new BigDecimal("500.00"));
        when(attendance.getOvertimeAmount())
                .thenReturn(BigDecimal.ZERO);
        when(attendance.getTotalAmount())
                .thenReturn(new BigDecimal("500.00"));

        when(paysheetItemRepository.existsByAttendanceDayId(10L))
                .thenReturn(false);

        Adjustment adjustment = new Adjustment();
        adjustment.setAmount(new BigDecimal("100.00"));
        adjustment.setStatus("PENDING");
        adjustment.setReason("Previous wage correction");

        when(adjustmentRepository
                .findByContractorIdAndStatusAndTargetPaysheetIsNull(1L, "PENDING"))
                .thenReturn(List.of(adjustment));

        when(paysheetRepository.save(any(Paysheet.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Paysheet result = paysheetService.createPaysheet(
                1L, LocalDate.of(2026, 12, 18));

        assertEquals(
                new BigDecimal("600.00"),
                result.getTotalAmount()
        );

        assertEquals(
                result,
                adjustment.getTargetPaysheet()
        );

        assertNull(adjustment.getAppliedAt());
        assertEquals("PENDING", adjustment.getStatus());

        verify(adjustmentRepository).save(adjustment);
    }

    @Test
    void shouldDeductNegativeAdjustmentFromNewPaysheet() {

        Contractor contractor = mock(Contractor.class);
        Worker worker = mock(Worker.class);
        AttendanceDay attendance = mock(AttendanceDay.class);

        when(contractorRepository.findById(1L))
                .thenReturn(Optional.of(contractor));

        when(paysheetRepository.findByContractorIdAndAttendanceDate(
                1L, LocalDate.of(2026, 12, 18)))
                .thenReturn(Optional.empty());

        when(attendanceDayRepository
                .findByWorkerContractorIdAndAttendanceDate(
                        1L, LocalDate.of(2026, 12, 18)))
                .thenReturn(List.of(attendance));

        when(attendance.getStatus()).thenReturn("FULL_DAY");
        when(attendance.getFinalized()).thenReturn(false);
        when(attendance.getWorker()).thenReturn(worker);
        when(attendance.getId()).thenReturn(10L);
        when(worker.getFullName()).thenReturn("Ravi Kumar");
        when(attendance.getDailyRate())
                .thenReturn(new BigDecimal("500.00"));
        when(attendance.getBaseAmount())
                .thenReturn(new BigDecimal("500.00"));
        when(attendance.getOvertimeAmount())
                .thenReturn(BigDecimal.ZERO);
        when(attendance.getTotalAmount())
                .thenReturn(new BigDecimal("500.00"));

        when(paysheetItemRepository.existsByAttendanceDayId(10L))
                .thenReturn(false);

        Adjustment adjustment = new Adjustment();
        adjustment.setAmount(new BigDecimal("-50.00"));
        adjustment.setStatus("PENDING");
        adjustment.setReason("Previous overpayment correction");

        when(adjustmentRepository
                .findByContractorIdAndStatusAndTargetPaysheetIsNull(1L, "PENDING"))
                .thenReturn(List.of(adjustment));

        when(paysheetRepository.save(any(Paysheet.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Paysheet result = paysheetService.createPaysheet(
                1L, LocalDate.of(2026, 12, 18));

        assertEquals(
                new BigDecimal("450.00"),
                result.getTotalAmount()
        );

        assertEquals(
                result,
                adjustment.getTargetPaysheet()
        );

        assertNull(adjustment.getAppliedAt());
        assertEquals("PENDING", adjustment.getStatus());

        verify(adjustmentRepository).save(adjustment);
    }
}
