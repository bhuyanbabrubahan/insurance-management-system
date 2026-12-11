package com.ims.payment.repository;

import java.util.List;
import java.util.Optional;

import java.math.BigDecimal;
import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import com.ims.payment.entity.Payment;
import com.ims.payment.enums.PaymentStatus;

public interface PaymentRepository
        extends JpaRepository<Payment, Long> {

    Optional<Payment> findByIdAndInsurerId(
        Long id,
        Long insurerId
    );

    List<Payment> findAllByPolicy_IdAndInsurerIdOrderByInitiatedAtDesc(
        Long policyId,
        Long insurerId
    );

    boolean existsByPolicy_IdAndStatus(
        Long policyId,
        PaymentStatus status
    );
    
    long countByInsurerId(Long insurerId);

    long countByInsurerIdAndStatus(
            Long insurerId,
            PaymentStatus status
    );

    @Query("""
        select coalesce(sum(p.amount), 0)
        from Payment p
        where p.insurerId = :insurerId
          and p.status = com.ims.payment.enums.PaymentStatus.SUCCESS
    """)
    BigDecimal sumSuccessfulPaymentsByInsurerId(
            @Param("insurerId") Long insurerId
    );

    @Query("""
        select p
        from Payment p
        where p.insurerId = :insurerId
          and (:status is null or p.status = :status)
          and (:fromDate is null or p.initiatedAt >= :fromDate)
          and (:toDate is null or p.initiatedAt <= :toDate)
        order by p.initiatedAt desc
    """)
    Page<Payment> findReportPage(
            @Param("insurerId") Long insurerId,
            @Param("status") PaymentStatus status,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            Pageable pageable
    );
    
    
}