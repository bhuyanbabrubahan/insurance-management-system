package com.ims.policy.repository;

import java.util.Optional;

import java.math.BigDecimal;
import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ims.policy.enums.QuoteStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ims.policy.entity.PremiumQuote;

public interface PremiumQuoteRepository
        extends JpaRepository<PremiumQuote, Long> {

    Optional<PremiumQuote> findByIdAndInsurerId(
        Long id,
        Long insurerId
    );
    
    long countByInsurerId(Long insurerId);

    long countByInsurerIdAndStatus(
            Long insurerId,
            QuoteStatus status
    );

    @Query("""
        select coalesce(sum(q.totalPremium), 0)
        from PremiumQuote q
        where q.insurerId = :insurerId
    """)
    BigDecimal sumQuotedPremiumByInsurerId(
            @Param("insurerId") Long insurerId
    );

    @Query("""
        select q
        from PremiumQuote q
        where q.insurerId = :insurerId
          and (:status is null or q.status = :status)
          and (:fromDate is null or q.createdAt >= :fromDate)
          and (:toDate is null or q.createdAt <= :toDate)
        order by q.createdAt desc
    """)
    Page<PremiumQuote> findReportPage(
            @Param("insurerId") Long insurerId,
            @Param("status") QuoteStatus status,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            Pageable pageable
    );
    
}