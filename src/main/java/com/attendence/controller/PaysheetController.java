
package com.attendence.controller;

import com.attendence.dto.PaysheetResponse;
import com.attendence.entity.Paysheet;
import com.attendence.service.PaysheetService;
import com.attendence.dto.PaysheetItemResponse;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/paysheets")
@CrossOrigin(origins = "http://localhost:5173")
public class PaysheetController {

    private final PaysheetService paysheetService;

    public PaysheetController(PaysheetService paysheetService) {
        this.paysheetService = paysheetService;
    }

    @PostMapping("/create")
    public Paysheet createPaysheet(
            @RequestParam Long contractorId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate attendanceDate) {

        return paysheetService.createPaysheet(
                contractorId, attendanceDate);
    }

@PostMapping("/{id}/cancel")
public PaysheetResponse cancelDraftPaysheet(
        @PathVariable Long id) {

    return paysheetService.cancelDraftPaysheet(id);
}


    @PostMapping("/{id}/approve")
    public PaysheetResponse approvePaysheet(
            @PathVariable Long id,
            @RequestBody Map<String, String> request) {

        return paysheetService.approvePaysheet(
                id, request.get("approvedBy"));
    }

    @PostMapping("/{id}/pay")
    public PaysheetResponse payPaysheet(
            @PathVariable Long id,
            @RequestBody Map<String, String> request) {

        return paysheetService.payPaysheet(
                id, request.get("paidBy"));
    }

    @GetMapping
    public List<PaysheetResponse> getAllPaysheets() {
        return paysheetService.getAllPaysheets();
    }

    @GetMapping("/{id}")
    public PaysheetResponse getPaysheet(@PathVariable Long id) {
        return paysheetService.getPaysheet(id);
    }

    @GetMapping("/contractor/{contractorId}")
    public List<PaysheetResponse> getByContractor(
            @PathVariable Long contractorId) {

        return paysheetService.getByContractor(contractorId);
    }

    @GetMapping("/status/{status}")
    public List<PaysheetResponse> getByStatus(
            @PathVariable String status) {

        return paysheetService.getByStatus(status);
    }
    @GetMapping("/{id}/items")
public List<PaysheetItemResponse> getPaysheetItems(
        @PathVariable Long id) {

    return paysheetService.getPaysheetItems(id);
}
}
