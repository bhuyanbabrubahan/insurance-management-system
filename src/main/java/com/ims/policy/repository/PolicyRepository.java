package com.ims.policy.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import java.math.BigDecimal;
import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ims.policy.entity.Policy;
import com.ims.policy.enums.PolicyStatus;

public interface PolicyRepository
        extends JpaRepository<Policy, Long> {

    Optional<Policy> findByIdAndInsurerId(
        Long id,
        Long insurerId
    );

    boolean existsByQuote_Id(Long quoteId);
    
    List<Policy> findAllByStatusAndPolicyEndDateBefore(
            PolicyStatus status,
            LocalDate date
    );
    
    long countByInsurerId(Long insurerId);

    long countByInsurerIdAndStatus(
            Long insurerId,
            PolicyStatus status
    );

    @Query("""
        select coalesce(sum(p.totalPremium), 0)
        from Policy p
        where p.insurerId = :insurerId
    """)
    BigDecimal sumTotalPremiumByInsurerId(
            @Param("insurerId") Long insurerId
    );

    @Query("""
        select p
        from Policy p
        where p.insurerId = :insurerId
          and (:status is null or p.status = :status)
          and (:fromDate is null or p.createdAt >= :fromDate)
          and (:toDate is null or p.createdAt <= :toDate)
        order by p.createdAt desc
    """)
    Page<Policy> findReportPage(
            @Param("insurerId") Long insurerId,
            @Param("status") PolicyStatus status,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            Pageable pageable
    );
    
}