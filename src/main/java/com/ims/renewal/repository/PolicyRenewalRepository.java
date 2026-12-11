package com.ims.renewal.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ims.renewal.entity.PolicyRenewal;
import com.ims.renewal.enums.PolicyRenewalStatus;

public interface PolicyRenewalRepository
        extends JpaRepository<PolicyRenewal, Long> {

    List<PolicyRenewal> findAllByOldPolicy_IdOrderByRenewalNumberDesc(
            Long oldPolicyId
    );

    Optional<PolicyRenewal> findByIdAndOldPolicy_Id(
            Long renewalId,
            Long oldPolicyId
    );

    boolean existsByOldPolicy_IdAndStatusIn(
            Long oldPolicyId,
            List<PolicyRenewalStatus> statuses
    );

    long countByOldPolicy_Id(Long oldPolicyId);

    Optional<PolicyRenewal> findByRenewedPolicy_Id(
            Long renewedPolicyId
    );
}