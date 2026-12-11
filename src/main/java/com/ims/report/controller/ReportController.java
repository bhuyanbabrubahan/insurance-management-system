package com.ims.report.controller;

import java.time.Instant;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.ims.common.response.ApiResponse;
import com.ims.payment.enums.PaymentStatus;
import com.ims.policy.enums.PolicyStatus;
import com.ims.policy.enums.QuoteStatus;
import com.ims.report.dto.DashboardReportResponse;
import com.ims.report.service.ReportService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/insurers/{insurerId}/reports")
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<DashboardReportResponse>> dashboard(
            @PathVariable Long insurerId) {

        return ResponseEntity.ok(ApiResponse.success(
                "Dashboard report fetched successfully",
                reportService.dashboard(insurerId)
        ));
    }

    @GetMapping("/policies")
    public ResponseEntity<ApiResponse<?>> policies(
            @PathVariable Long insurerId,
            @RequestParam(required = false) PolicyStatus status,
            @RequestParam(required = false) Instant fromDate,
            @RequestParam(required = false) Instant toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(ApiResponse.success(
                "Policy report fetched successfully",
                reportService.policies(
                        insurerId, status, fromDate, toDate,
                        PageRequest.of(page, size)
                )
        ));
    }

    @GetMapping("/premiums")
    public ResponseEntity<ApiResponse<?>> premiums(
            @PathVariable Long insurerId,
            @RequestParam(required = false) QuoteStatus status,
            @RequestParam(required = false) Instant fromDate,
            @RequestParam(required = false) Instant toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(ApiResponse.success(
                "Premium report fetched successfully",
                reportService.premiums(
                        insurerId, status, fromDate, toDate,
                        PageRequest.of(page, size)
                )
        ));
    }

    @GetMapping("/payments")
    public ResponseEntity<ApiResponse<?>> payments(
            @PathVariable Long insurerId,
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) Instant fromDate,
            @RequestParam(required = false) Instant toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(ApiResponse.success(
                "Payment report fetched successfully",
                reportService.payments(
                        insurerId, status, fromDate, toDate,
                        PageRequest.of(page, size)
                )
        ));
    }

    @GetMapping("/claims")
    public ResponseEntity<ApiResponse<?>> claims(
            @PathVariable Long insurerId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Instant fromDate,
            @RequestParam(required = false) Instant toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(ApiResponse.success(
                "Claims report fetched successfully",
                reportService.claims(
                        insurerId, status, fromDate, toDate,
                        PageRequest.of(page, size)
                )
        ));
    }

    @GetMapping("/settlements")
    public ResponseEntity<ApiResponse<?>> settlements(
            @PathVariable Long insurerId,
            @RequestParam(required = false) Instant fromDate,
            @RequestParam(required = false) Instant toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(ApiResponse.success(
                "Settlement report fetched successfully",
                reportService.settlements(
                        insurerId, fromDate, toDate,
                        PageRequest.of(page, size)
                )
        ));
    }
    
    @GetMapping("/insurer")
    public ResponseEntity<ApiResponse<?>> insurer(
            @PathVariable Long insurerId) {

        return ResponseEntity.ok(ApiResponse.success(
                "Insurer report fetched successfully",
                reportService.insurer(insurerId)
        ));
    }
}