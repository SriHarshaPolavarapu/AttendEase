package com.attendence.service;

import com.attendence.dto.PaysheetResponse;
import com.attendence.dto.PaysheetItemResponse;
import com.attendence.entity.Adjustment;
import com.attendence.entity.AttendanceDay;
import com.attendence.entity.Contractor;
import com.attendence.entity.Paysheet;
import com.attendence.entity.PaysheetItem;
import com.attendence.enums.PaysheetStatus;
import com.attendence.repository.AdjustmentRepository;
import com.attendence.repository.AttendanceDayRepository;
import com.attendence.repository.ContractorRepository;
import com.attendence.repository.PaysheetItemRepository;
import com.attendence.repository.PaysheetRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PaysheetService {

    private final PaysheetRepository paysheetRepository;
    private final ContractorRepository contractorRepository;
    private final AttendanceDayRepository attendanceDayRepository;
    private final PaysheetItemRepository paysheetItemRepository;
    private final AdjustmentRepository adjustmentRepository;

    public PaysheetService(
            PaysheetRepository paysheetRepository,
            ContractorRepository contractorRepository,
            AttendanceDayRepository attendanceDayRepository,
            PaysheetItemRepository paysheetItemRepository,
            AdjustmentRepository adjustmentRepository) {

        this.paysheetRepository = paysheetRepository;
        this.contractorRepository = contractorRepository;
        this.attendanceDayRepository = attendanceDayRepository;
        this.paysheetItemRepository = paysheetItemRepository;
        this.adjustmentRepository = adjustmentRepository;
    }

    @Transactional
    public Paysheet createPaysheet(
            Long contractorId,
            LocalDate attendanceDate) {

        if (contractorId == null || attendanceDate == null) {
            throw new IllegalArgumentException(
                    "Contractor ID and attendance date are required");
        }

        Contractor contractor = contractorRepository
                .findById(contractorId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Contractor not found"));

        if (paysheetRepository
                .findByContractorIdAndAttendanceDate(
                        contractorId, attendanceDate)
                .isPresent()) {

            throw new IllegalStateException(
                    "Paysheet already exists for this contractor and date");
        }

        List<AttendanceDay> attendanceDays =
                attendanceDayRepository
                        .findByWorkerContractorIdAndAttendanceDate(
                                contractorId, attendanceDate);

        if (attendanceDays.isEmpty()) {
            throw new IllegalStateException(
                    "No attendance records found for this contractor and date");
        }

        Paysheet paysheet = new Paysheet();
        paysheet.setContractor(contractor);
        paysheet.setAttendanceDate(attendanceDate);
        paysheet.setStatus(PaysheetStatus.DRAFT.name());

        BigDecimal totalAmount = BigDecimal.ZERO;

        List<PaysheetItem> items = new ArrayList<>();

        Map<Long, PaysheetItem> itemsByWorkerId = new HashMap<>();

        for (AttendanceDay attendance : attendanceDays) {

            if ("INCOMPLETE".equals(attendance.getStatus())) {
                continue;
            }

            if (Boolean.TRUE.equals(attendance.getFinalized())) {
                throw new IllegalStateException(
                        "Attendance is already finalized for worker ID "
                                + attendance.getWorker().getId());
            }

            if (paysheetItemRepository.existsByAttendanceDayId(
                    attendance.getId())) {
                throw new IllegalStateException(
                        "Attendance already belongs to another paysheet");
            }

            PaysheetItem item = new PaysheetItem();

            item.setAttendanceDay(attendance);
            item.setWorkerNameSnapshot(
                    attendance.getWorker().getFullName());
            item.setDailyRateSnapshot(attendance.getDailyRate());
            item.setBaseAmount(attendance.getBaseAmount());
            item.setOvertimeAmount(attendance.getOvertimeAmount());
            item.setAdjustmentAmount(BigDecimal.ZERO);

            BigDecimal itemTotal = attendance.getTotalAmount()
                    .setScale(2, RoundingMode.HALF_UP);

            item.setTotalAmount(itemTotal);

            Long workerId = attendance.getWorker().getId();

            itemsByWorkerId.put(workerId, item);
            items.add(item);

            totalAmount = totalAmount.add(itemTotal);
        }

        if (items.isEmpty()) {
            throw new IllegalStateException(
                    "No complete attendance records available for paysheet");
        }

        List<Adjustment> pendingAdjustments =
                adjustmentRepository
                        .findByContractorIdAndStatusAndTargetPaysheetIsNull(
                                contractorId, "PENDING");

        List<Adjustment> adjustmentsToAttach = new ArrayList<>();

        BigDecimal contractorAdjustmentTotal = BigDecimal.ZERO;

        for (Adjustment adjustment : pendingAdjustments) {

            if (adjustment.getAmount() == null) {
                throw new IllegalStateException(
                        "Adjustment amount cannot be null");
            }

            if (adjustment.getWorker() == null) {

                contractorAdjustmentTotal =
                        contractorAdjustmentTotal.add(
                                adjustment.getAmount());

                adjustmentsToAttach.add(adjustment);

            } else {

                Long workerId = adjustment.getWorker().getId();

                PaysheetItem matchingItem =
                        itemsByWorkerId.get(workerId);


                if (matchingItem == null) {
                    continue;
                }

                BigDecimal workerAdjustment =
                        matchingItem.getAdjustmentAmount()
                                .add(adjustment.getAmount());

                BigDecimal updatedItemTotal =
                        matchingItem.getTotalAmount()
                                .add(adjustment.getAmount());

                if (updatedItemTotal.compareTo(BigDecimal.ZERO) < 0) {
                    throw new IllegalStateException(
                            "Adjustments exceed the payable amount for worker "
                                    + workerId);
                }

                matchingItem.setAdjustmentAmount(workerAdjustment);
                matchingItem.setTotalAmount(
                        updatedItemTotal.setScale(
                                2, RoundingMode.HALF_UP));

                totalAmount = totalAmount.add(
                        adjustment.getAmount());

                adjustmentsToAttach.add(adjustment);
            }
        }

        totalAmount = totalAmount.add(contractorAdjustmentTotal);

        totalAmount = totalAmount.setScale(
                2, RoundingMode.HALF_UP);

        if (totalAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException(
                    "Total paysheet amount cannot be negative. "
                            + "Review contractor-level deductions.");
        }

        paysheet.setTotalAmount(totalAmount);

        Paysheet savedPaysheet =
                paysheetRepository.save(paysheet);

        for (PaysheetItem item : items) {
            item.setPaysheet(savedPaysheet);
            paysheetItemRepository.save(item);
        }


        for (Adjustment adjustment : adjustmentsToAttach) {
            adjustment.setTargetPaysheet(savedPaysheet);
            adjustmentRepository.save(adjustment);
        }

        return savedPaysheet;
    }

@Transactional
public PaysheetResponse cancelDraftPaysheet(Long paysheetId) {

    Paysheet paysheet = paysheetRepository
            .findByIdForUpdate(paysheetId)
            .orElseThrow(() ->
                    new IllegalArgumentException("Paysheet not found"));

    if (!PaysheetStatus.DRAFT.name().equals(paysheet.getStatus())) {
        throw new IllegalStateException(
                "Only DRAFT paysheets can be cancelled");
    }

    // Release pending adjustments reserved by this draft.
    List<Adjustment> attachedAdjustments =
            adjustmentRepository.findByTargetPaysheetId(paysheetId);

    for (Adjustment adjustment : attachedAdjustments) {

        if ("PENDING".equals(adjustment.getStatus())) {
            adjustment.setTargetPaysheet(null);
            adjustmentRepository.save(adjustment);
        }
    }

    // Delete draft items but preserve attendance records.
    paysheetItemRepository.deleteByPaysheetId(paysheetId);

    // Preserve the paysheet as a cancelled historical record.
    paysheet.setStatus(PaysheetStatus.CANCELLED.name());

    Paysheet savedPaysheet =
            paysheetRepository.save(paysheet);

    return new PaysheetResponse(savedPaysheet);
}


    @Transactional
    public PaysheetResponse approvePaysheet(
            Long paysheetId,
            String approvedBy) {

        Paysheet paysheet = paysheetRepository
                .findByIdForUpdate(paysheetId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Paysheet not found"));

        if (!PaysheetStatus.DRAFT.name().equals(paysheet.getStatus())) {
            throw new IllegalStateException(
                    "Only DRAFT paysheets can be approved");
        }

        if (approvedBy == null || approvedBy.isBlank()) {
            throw new IllegalArgumentException(
                    "Approver name is required");
        }

        List<PaysheetItem> items =
                paysheetItemRepository.findByPaysheetId(paysheetId);

        if (items.isEmpty()) {
            throw new IllegalStateException(
                    "Cannot approve an empty paysheet");
        }

        for (PaysheetItem item : items) {

            AttendanceDay attendance = item.getAttendanceDay();

            if (Boolean.TRUE.equals(attendance.getFinalized())) {
                throw new IllegalStateException(
                        "Attendance already finalized for worker ID "
                                + attendance.getWorker().getId());
            }

            attendance.setFinalized(true);
        }

        List<Adjustment> attachedAdjustments =
                adjustmentRepository.findByTargetPaysheetId(paysheetId);

        OffsetDateTime appliedTime = OffsetDateTime.now();

        for (Adjustment adjustment : attachedAdjustments) {

            if ("CANCELLED".equals(adjustment.getStatus())) {
                throw new IllegalStateException(
                        "A cancelled adjustment is attached to this paysheet");
            }

            if ("PENDING".equals(adjustment.getStatus())) {
                adjustment.setStatus("APPLIED");
                adjustment.setAppliedAt(appliedTime);
                adjustmentRepository.save(adjustment);
            }
        }

        paysheet.setStatus(PaysheetStatus.APPROVED.name());
        paysheet.setApprovedBy(approvedBy.trim());
        paysheet.setApprovedAt(appliedTime);

        Paysheet savedPaysheet =
                paysheetRepository.save(paysheet);

        return new PaysheetResponse(savedPaysheet);
    }

    @Transactional
    public PaysheetResponse payPaysheet(
            Long paysheetId,
            String paidBy) {

        Paysheet paysheet = paysheetRepository
                .findByIdForUpdate(paysheetId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Paysheet not found"));

        if (!PaysheetStatus.APPROVED.name().equals(paysheet.getStatus())) {
            throw new IllegalStateException(
                    "Only APPROVED paysheets can be paid");
        }

        if (paidBy == null || paidBy.isBlank()) {
            throw new IllegalArgumentException(
                    "Payer name is required");
        }

        paysheet.setStatus(PaysheetStatus.PAID.name());
        paysheet.setPaidBy(paidBy.trim());
        paysheet.setPaidAt(OffsetDateTime.now());

        Paysheet savedPaysheet =
                paysheetRepository.save(paysheet);

        return new PaysheetResponse(savedPaysheet);
    }

    @Transactional(readOnly = true)
    public List<PaysheetResponse> getAllPaysheets() {

        return paysheetRepository.findAll()
                .stream()
                .map(PaysheetResponse::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PaysheetResponse getPaysheet(Long id) {

        Paysheet paysheet = paysheetRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Paysheet not found"));

        return new PaysheetResponse(paysheet);
    }

    @Transactional(readOnly = true)
    public List<PaysheetResponse> getByContractor(Long contractorId) {

        return paysheetRepository.findByContractorId(contractorId)
                .stream()
                .map(PaysheetResponse::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PaysheetResponse> getByStatus(String status) {

        PaysheetStatus validatedStatus;

        try {
            validatedStatus = PaysheetStatus.valueOf(
                    status == null ? "" : status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Invalid paysheet status: " + status);
        }

        return paysheetRepository
                .findByStatus(validatedStatus.name())
                .stream()
                .map(PaysheetResponse::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PaysheetItemResponse> getPaysheetItems(
            Long paysheetId) {

        if (!paysheetRepository.existsById(paysheetId)) {
            throw new IllegalArgumentException("Paysheet not found");
        }

        return paysheetItemRepository.findByPaysheetId(paysheetId)
                .stream()
                .map(PaysheetItemResponse::new)
                .collect(Collectors.toList());
    }
}
