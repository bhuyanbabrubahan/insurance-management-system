package com.ims.report.service.impl;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ims.common.security.ResourceOwnershipGuard;
import com.ims.insurer.repository.InsurerRepository;
import com.ims.payment.entity.Payment;
import com.ims.payment.enums.PaymentStatus;
import com.ims.payment.repository.PaymentRepository;
import com.ims.policy.entity.Policy;
import com.ims.policy.entity.PremiumQuote;
import com.ims.policy.enums.PolicyStatus;
import com.ims.policy.enums.QuoteStatus;
import com.ims.policy.repository.PolicyRepository;
import com.ims.policy.repository.PremiumQuoteRepository;
import com.ims.report.dto.ClaimReportRow;
import com.ims.report.dto.DashboardReportResponse;
import com.ims.report.dto.InsurerReportResponse;
import com.ims.report.dto.PaymentReportRow;
import com.ims.report.dto.PolicyReportRow;
import com.ims.report.dto.PremiumReportRow;
import com.ims.report.service.ReportService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private final PolicyRepository policyRepository;
    private final PremiumQuoteRepository quoteRepository;
    private final PaymentRepository paymentRepository;
    private final ResourceOwnershipGuard ownershipGuard;
    private final JdbcTemplate jdbcTemplate;
    private final InsurerRepository insurerRepository;

    @Override
    public DashboardReportResponse dashboard(Long insurerId) {
        assertInsurerAccess(insurerId);

        long totalPolicies =
                policyRepository.countByInsurerId(insurerId);

        long activePolicies =
                policyRepository.countByInsurerIdAndStatus(
                        insurerId, PolicyStatus.ACTIVE);

        long expiredPolicies =
                policyRepository.countByInsurerIdAndStatus(
                        insurerId, PolicyStatus.EXPIRED);

        long pendingPolicies =
                policyRepository.countByInsurerIdAndStatus(
                        insurerId, PolicyStatus.PENDING_PAYMENT);

        long totalQuotes =
                quoteRepository.countByInsurerId(insurerId);

        long quotedCount =
                quoteRepository.countByInsurerIdAndStatus(
                        insurerId, QuoteStatus.QUOTED);

        BigDecimal totalQuotedPremium =
                quoteRepository.sumQuotedPremiumByInsurerId(insurerId);

        long totalPayments =
                paymentRepository.countByInsurerId(insurerId);

        long successfulPayments =
                paymentRepository.countByInsurerIdAndStatus(
                        insurerId, PaymentStatus.SUCCESS);

        long failedPayments =
                paymentRepository.countByInsurerIdAndStatus(
                        insurerId, PaymentStatus.FAILED);

        BigDecimal collectedAmount =
                paymentRepository.sumSuccessfulPaymentsByInsurerId(
                        insurerId);

        Map<String, Object> claimStats = jdbcTemplate.queryForMap(
                """
                SELECT
                    COUNT(*) AS total_claims,
                    COALESCE(SUM(
                        CASE WHEN claim_status = 'SETTLED'
                             THEN 1 ELSE 0 END
                    ), 0) AS settled_claims,
                    COALESCE(SUM(claimed_amount), 0)
                        AS total_claimed_amount,
                    COALESCE(SUM(
                        CASE WHEN claim_status = 'SETTLED'
                             THEN COALESCE(approved_amount, 0)
                             ELSE 0 END
                    ), 0) AS total_settled_amount
                FROM claims
                WHERE insurer_id = ?
                """,
                insurerId
        );

        return new DashboardReportResponse(
                totalPolicies,
                activePolicies,
                expiredPolicies,
                pendingPolicies,
                totalQuotes,
                quotedCount,
                zeroIfNull(totalQuotedPremium),
                totalPayments,
                successfulPayments,
                failedPayments,
                zeroIfNull(collectedAmount),
                asLong(claimStats.get("total_claims")),
                asLong(claimStats.get("settled_claims")),
                asDecimal(claimStats.get("total_claimed_amount")),
                asDecimal(claimStats.get("total_settled_amount"))
        );
    }

    @Override
    public Page<PolicyReportRow> policies(
            Long insurerId,
            PolicyStatus status,
            Instant fromDate,
            Instant toDate,
            Pageable pageable) {

        assertInsurerAccess(insurerId);
        validateDateRange(fromDate, toDate);
        validatePageable(pageable);

        return policyRepository.findReportPage(
                insurerId, status, fromDate, toDate, pageable
        ).map(this::toPolicyRow);
    }

    @Override
    public Page<PremiumReportRow> premiums(
            Long insurerId,
            QuoteStatus status,
            Instant fromDate,
            Instant toDate,
            Pageable pageable) {

        assertInsurerAccess(insurerId);
        validateDateRange(fromDate, toDate);
        validatePageable(pageable);

        return quoteRepository.findReportPage(
                insurerId, status, fromDate, toDate, pageable
        ).map(this::toPremiumRow);
    }

    @Override
    public Page<PaymentReportRow> payments(
            Long insurerId,
            PaymentStatus status,
            Instant fromDate,
            Instant toDate,
            Pageable pageable) {

        assertInsurerAccess(insurerId);
        validateDateRange(fromDate, toDate);
        validatePageable(pageable);

        return paymentRepository.findReportPage(
                insurerId, status, fromDate, toDate, pageable
        ).map(this::toPaymentRow);
    }

    @Override
    public Page<ClaimReportRow> claims(
            Long insurerId,
            String status,
            Instant fromDate,
            Instant toDate,
            Pageable pageable) {

        return claimPage(
                insurerId, status, fromDate, toDate, pageable, false
        );
    }

    @Override
    public Page<ClaimReportRow> settlements(
            Long insurerId,
            Instant fromDate,
            Instant toDate,
            Pageable pageable) {

        return claimPage(
                insurerId, "SETTLED", fromDate, toDate, pageable, true
        );
    }

    private Page<ClaimReportRow> claimPage(
            Long insurerId,
            String status,
            Instant fromDate,
            Instant toDate,
            Pageable pageable,
            boolean settledOnly) {

        assertInsurerAccess(insurerId);
        validateDateRange(fromDate, toDate);
        validatePageable(pageable);

        StringBuilder where = new StringBuilder(
                " WHERE insurer_id = ? "
        );

        List<Object> params = new ArrayList<>();
        params.add(insurerId);

        if (status != null && !status.isBlank()) {
            where.append(" AND claim_status = ? ");
            params.add(status.trim().toUpperCase());
        }

        String dateColumn = settledOnly ? "settled_at" : "created_at";

        if (fromDate != null) {
            where.append(" AND ").append(dateColumn).append(" >= ? ");
            params.add(Timestamp.from(fromDate));
        }

        if (toDate != null) {
            where.append(" AND ").append(dateColumn).append(" <= ? ");
            params.add(Timestamp.from(toDate));
        }

        String countSql = "SELECT COUNT(*) FROM claims " + where;

        Long total = jdbcTemplate.queryForObject(
                countSql,
                Long.class,
                params.toArray()
        );

        String dataSql = """
                SELECT id, claim_number, policy_id, claim_type,
                       incident_date, claimed_amount, approved_amount,
                       claim_status, settlement_reference,
                       created_at, settled_at
                FROM claims
                """ + where + """
                ORDER BY created_at DESC
                LIMIT ? OFFSET ?
                """;

        List<Object> dataParams = new ArrayList<>(params);
        dataParams.add(pageable.getPageSize());
        dataParams.add(pageable.getOffset());

        List<ClaimReportRow> rows = jdbcTemplate.query(
                dataSql,
                (rs, rowNum) -> {
                    Timestamp created = rs.getTimestamp("created_at");
                    Timestamp settled = rs.getTimestamp("settled_at");

                    return new ClaimReportRow(
                            rs.getLong("id"),
                            rs.getString("claim_number"),
                            rs.getLong("policy_id"),
                            rs.getString("claim_type"),
                            rs.getObject(
                                    "incident_date", LocalDate.class),
                            rs.getBigDecimal("claimed_amount"),
                            rs.getBigDecimal("approved_amount"),
                            rs.getString("claim_status"),
                            rs.getString("settlement_reference"),
                            created == null ? null : created.toInstant(),
                            settled == null ? null : settled.toInstant()
                    );
                },
                dataParams.toArray()
        );

        long totalElements = total == null ? 0L : total.longValue();

        return new PageImpl<ClaimReportRow>(
                rows,
                pageable,
                totalElements
        );
    }

    private PolicyReportRow toPolicyRow(Policy policy) {
        return new PolicyReportRow(
                policy.getId(),
                policy.getPolicyNumber(),
                policy.getCustomer().getFullName(),
                policy.getPlan().getPlanName(),
                policy.getStatus(),
                policy.getSumInsured(),
                policy.getTotalPremium(),
                policy.getPolicyStartDate(),
                policy.getPolicyEndDate(),
                policy.getCreatedAt()
        );
    }

    private PremiumReportRow toPremiumRow(PremiumQuote quote) {
        return new PremiumReportRow(
                quote.getId(),
                quote.getQuoteNumber(),
                quote.getCustomer().getFullName(),
                quote.getPlan().getPlanName(),
                quote.getSumInsured(),
                quote.getBasePremium(),
                quote.getTaxAmount(),
                quote.getTotalPremium(),
                quote.getPremiumFrequency(),
                quote.getStatus(),
                quote.getValidUntil(),
                quote.getCreatedAt()
        );
    }

    private PaymentReportRow toPaymentRow(Payment payment) {
        return new PaymentReportRow(
                payment.getId(),
                payment.getPaymentReference(),
                payment.getReceiptNumber(),
                payment.getPolicy().getPolicyNumber(),
                payment.getAmount(),
                payment.getPaymentMethod(),
                payment.getStatus(),
                payment.getInitiatedAt(),
                payment.getPaidAt()
        );
    }

    private void assertInsurerAccess(Long insurerId) {
        if (insurerId == null) {
            throw new IllegalArgumentException("Insurer ID is required");
        }

        if (!ownershipGuard.isSuperAdmin()
                && !insurerId.equals(ownershipGuard.currentInsurerId())) {
            throw new AccessDeniedException(
                    "You are not authorized to access this insurer report"
            );
        }
    }

    private void validateDateRange(Instant fromDate, Instant toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException(
                    "fromDate cannot be after toDate"
            );
        }
    }

    private void validatePageable(Pageable pageable) {
        if (pageable == null
                || pageable.getPageSize() < 1
                || pageable.getPageSize() > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100"
            );
        }
    }

    private long asLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }

    private BigDecimal asDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        return new BigDecimal(value.toString());
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
    
    @Override
    public InsurerReportResponse insurer(Long insurerId) {
        assertInsurerAccess(insurerId);

        var insurer = insurerRepository.findById(insurerId)
                .orElseThrow(() ->
                        new com.ims.common.exception.ResourceNotFoundException(
                                "Insurer not found with ID: " + insurerId
                        )
                );

        return new InsurerReportResponse(
                insurer.getId(),
                insurer.getInsurerCode(),
                insurer.getCompanyName(),
                insurer.getRegistrationNumber(),
                insurer.getContactEmail(),
                insurer.getContactPhone(),
                insurer.getStatus(),
                insurer.getCreatedAt()
        );
    }
}