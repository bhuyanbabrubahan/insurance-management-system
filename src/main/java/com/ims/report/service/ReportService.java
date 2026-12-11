package com.ims.report.service;

import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.ims.payment.enums.PaymentStatus;
import com.ims.policy.enums.PolicyStatus;
import com.ims.policy.enums.QuoteStatus;
import com.ims.report.dto.ClaimReportRow;
import com.ims.report.dto.DashboardReportResponse;
import com.ims.report.dto.InsurerReportResponse;
import com.ims.report.dto.PaymentReportRow;
import com.ims.report.dto.PolicyReportRow;
import com.ims.report.dto.PremiumReportRow;

public interface ReportService {

    DashboardReportResponse dashboard(Long insurerId);

    Page<PolicyReportRow> policies(
            Long insurerId,
            PolicyStatus status,
            Instant fromDate,
            Instant toDate,
            Pageable pageable
    );

    Page<PremiumReportRow> premiums(
            Long insurerId,
            QuoteStatus status,
            Instant fromDate,
            Instant toDate,
            Pageable pageable
    );

    Page<PaymentReportRow> payments(
            Long insurerId,
            PaymentStatus status,
            Instant fromDate,
            Instant toDate,
            Pageable pageable
    );

    Page<ClaimReportRow> claims(
            Long insurerId,
            String status,
            Instant fromDate,
            Instant toDate,
            Pageable pageable
    );

    Page<ClaimReportRow> settlements(
            Long insurerId,
            Instant fromDate,
            Instant toDate,
            Pageable pageable
    );
    
    InsurerReportResponse insurer(Long insurerId);
}