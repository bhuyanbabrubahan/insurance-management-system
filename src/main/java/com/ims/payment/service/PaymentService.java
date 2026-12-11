package com.ims.payment.service;

import java.util.List;

import com.ims.payment.dto.PaymentInitiateRequest;
import com.ims.payment.dto.PaymentReceiptResponse;
import com.ims.payment.dto.PaymentResponse;
import com.ims.payment.dto.PaymentSettlementRequest;

public interface PaymentService {

    PaymentResponse initiate(PaymentInitiateRequest request);

    PaymentResponse settle(
        Long paymentId,
        PaymentSettlementRequest request
    );

    PaymentResponse getById(Long paymentId);

    List<PaymentResponse> getPolicyPaymentHistory(Long policyId);

    PaymentReceiptResponse getReceipt(Long paymentId);
}