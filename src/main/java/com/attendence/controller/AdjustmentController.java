
package com.attendence.controller;

import com.attendence.dto.AdjustmentResponse;
import com.attendence.entity.Adjustment;
import com.attendence.service.AdjustmentService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/adjustments")
@CrossOrigin(origins = "http://localhost:5173")
public class AdjustmentController {

    private final AdjustmentService adjustmentService;

    public AdjustmentController(AdjustmentService adjustmentService) {
        this.adjustmentService = adjustmentService;
    }

    @PostMapping
    public ResponseEntity<AdjustmentResponse> createAdjustment(
            @RequestParam Long contractorId,
            @RequestParam(required = false) Long workerId,
            @RequestParam String adjustmentType,
            @RequestParam BigDecimal amount,
            @RequestParam String reason) {

        Adjustment adjustment = adjustmentService.createAdjustment(
                contractorId,
                workerId,
                adjustmentType,
                amount,
                reason);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new AdjustmentResponse(adjustment));
    }

    @GetMapping("/contractor/{contractorId}")
    public ResponseEntity<List<AdjustmentResponse>> getContractorAdjustments(
            @PathVariable Long contractorId) {

        return ResponseEntity.ok(
                adjustmentService.getContractorAdjustments(contractorId));
    }

    @GetMapping("/contractor/{contractorId}/pending")
    public ResponseEntity<List<AdjustmentResponse>> getPendingAdjustments(
            @PathVariable Long contractorId) {

        return ResponseEntity.ok(
                adjustmentService.getPendingAdjustments(contractorId));
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<AdjustmentResponse>> getAdjustmentsByStatus(
            @PathVariable String status) {

        return ResponseEntity.ok(
                adjustmentService.getAdjustmentsByStatus(status));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<AdjustmentResponse> cancelAdjustment(
            @PathVariable Long id,
            @RequestParam String cancelledBy,
            @RequestParam String cancellationReason) {

        return ResponseEntity.ok(
                adjustmentService.cancelAdjustment(
                        id, cancelledBy, cancellationReason));
    }
}
