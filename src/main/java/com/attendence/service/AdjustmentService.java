package com.attendence.service;

import com.attendence.dto.AdjustmentResponse;
import com.attendence.entity.Adjustment;
import com.attendence.entity.Contractor;
import com.attendence.entity.Worker;
import com.attendence.repository.AdjustmentRepository;
import com.attendence.repository.ContractorRepository;
import com.attendence.repository.WorkerRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Service
public class AdjustmentService {

    private final AdjustmentRepository adjustmentRepository;
    private final ContractorRepository contractorRepository;
    private final WorkerRepository workerRepository;

    public AdjustmentService(
            AdjustmentRepository adjustmentRepository,
            ContractorRepository contractorRepository,
            WorkerRepository workerRepository) {

        this.adjustmentRepository = adjustmentRepository;
        this.contractorRepository = contractorRepository;
        this.workerRepository = workerRepository;
    }

    @Transactional
    public Adjustment createAdjustment(
            Long contractorId,
            Long workerId,
            String adjustmentType,
            BigDecimal amount,
            String reason) {

        if (contractorId == null) {
            throw new IllegalArgumentException("Contractor ID is required");
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Amount must be greater than zero");
        }

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(
                    "Adjustment reason is required");
        }

        if (adjustmentType == null || adjustmentType.isBlank()) {
            throw new IllegalArgumentException(
                    "Adjustment type is required");
        }

        String type = adjustmentType.trim().toUpperCase();

        if (!List.of("BONUS", "ALLOWANCE", "DEDUCTION", "ADVANCE")
                .contains(type)) {
            throw new IllegalArgumentException(
                    "Invalid adjustment type");
        }

        Contractor contractor = contractorRepository.findById(contractorId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Contractor not found"));

        Worker worker = null;

        if (workerId != null) {
            worker = workerRepository.findById(workerId)
                    .orElseThrow(() ->
                            new IllegalArgumentException("Worker not found"));

            if (!worker.getContractor().getId().equals(contractorId)) {
                throw new IllegalArgumentException(
                        "Selected worker does not belong to this contractor");
            }

            if (!Boolean.TRUE.equals(worker.getActive())) {
                throw new IllegalArgumentException(
                        "Cannot assign an adjustment to an inactive worker");
            }
        }

        BigDecimal signedAmount = amount;

        if ("DEDUCTION".equals(type) || "ADVANCE".equals(type)) {
            signedAmount = amount.negate();
        }

        Adjustment adjustment = new Adjustment();
        adjustment.setContractor(contractor);
        adjustment.setWorker(worker);
        adjustment.setAdjustmentType(type);
        adjustment.setStatus("PENDING");
        adjustment.setAmount(signedAmount);
        adjustment.setReason(reason.trim());

        return adjustmentRepository.save(adjustment);
    }

    @Transactional(readOnly = true)
    public List<AdjustmentResponse> getPendingAdjustments(Long contractorId) {

        return adjustmentRepository
                .findByContractorIdAndStatusAndTargetPaysheetIsNull(
                        contractorId, "PENDING")
                .stream()
                .map(AdjustmentResponse::new)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdjustmentResponse> getContractorAdjustments(
            Long contractorId) {

        return adjustmentRepository.findByContractorId(contractorId)
                .stream()
                .map(AdjustmentResponse::new)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdjustmentResponse> getAdjustmentsByStatus(String status) {

        String validatedStatus = validateStatus(status);

        return adjustmentRepository.findByStatus(validatedStatus)
                .stream()
                .map(AdjustmentResponse::new)
                .toList();
    }

    @Transactional
    public AdjustmentResponse cancelAdjustment(
            Long adjustmentId,
            String cancelledBy,
            String cancellationReason) {

        if (cancelledBy == null || cancelledBy.isBlank()) {
            throw new IllegalArgumentException(
                    "Cancelled by is required");
        }

        if (cancellationReason == null || cancellationReason.isBlank()) {
            throw new IllegalArgumentException(
                    "Cancellation reason is required");
        }

        Adjustment adjustment = adjustmentRepository.findById(adjustmentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Adjustment not found"));

        if (!"PENDING".equals(adjustment.getStatus())) {
            throw new IllegalStateException(
                    "Only pending adjustments can be cancelled");
        }

        if (adjustment.getTargetPaysheet() != null) {
            throw new IllegalStateException(
                    "Adjustment is attached to a paysheet and cannot be cancelled");
        }

        adjustment.setStatus("CANCELLED");
        adjustment.setCancelledAt(OffsetDateTime.now());
        adjustment.setCancelledBy(cancelledBy.trim());
        adjustment.setCancellationReason(cancellationReason.trim());

        return new AdjustmentResponse(
                adjustmentRepository.save(adjustment));
    }

    private String validateStatus(String status) {

        if (status == null) {
            throw new IllegalArgumentException(
                    "Adjustment status is required");
        }

        String value = status.trim().toUpperCase();

        if (!List.of("PENDING", "APPLIED", "CANCELLED")
                .contains(value)) {
            throw new IllegalArgumentException(
                    "Invalid adjustment status");
        }

        return value;
    }
}
