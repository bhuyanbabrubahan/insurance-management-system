package com.ims.payment.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.ims.common.response.ApiResponse;

import com.ims.payment.dto.PaymentInitiateRequest;
import com.ims.payment.dto.PaymentReceiptResponse;
import com.ims.payment.dto.PaymentResponse;
import com.ims.payment.dto.PaymentSettlementRequest;
import com.ims.payment.service.PaymentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    // INITIATE PAYMENT
    @PostMapping
    public ResponseEntity<ApiResponse<PaymentResponse>> initiate(
            @Valid @RequestBody PaymentInitiateRequest request) {

        PaymentResponse response =
            paymentService.initiate(request);

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(
                ApiResponse.success(
                    "Payment initiated successfully",
                    response
                )
            );
    }

    // RECORD PAYMENT SETTLEMENT
    // SUPER_ADMIN ONLY
    @PostMapping("/{paymentId}/settlement")
    public ResponseEntity<ApiResponse<PaymentResponse>> settle(
            @PathVariable Long paymentId,
            @Valid @RequestBody PaymentSettlementRequest request) {

        PaymentResponse response =
            paymentService.settle(paymentId, request);

        return ResponseEntity.ok(
            ApiResponse.success(
                "Payment settlement recorded successfully",
                response
            )
        );
    }

    // GET PAYMENT
    @GetMapping("/{paymentId}")
    public ResponseEntity<ApiResponse<PaymentResponse>> getById(
            @PathVariable Long paymentId) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Payment details fetched successfully",
                paymentService.getById(paymentId)
            )
        );
    }

    // PAYMENT HISTORY FOR A POLICY
    @GetMapping("/policies/{policyId}")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> history(
            @PathVariable Long policyId) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Payment history fetched successfully",
                paymentService.getPolicyPaymentHistory(policyId)
            )
        );
    }

    // RECEIPT
    @GetMapping("/{paymentId}/receipt")
    public ResponseEntity<ApiResponse<PaymentReceiptResponse>> receipt(
            @PathVariable Long paymentId) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Payment receipt fetched successfully",
                paymentService.getReceipt(paymentId)
            )
        );
    }
}