
package com.ims.claim.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.ims.claim.entity.Claim;
import com.ims.claim.enums.ClaimStatus;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

    Page<Claim> findAllByInsurerId(
        Long insurerId,
        Pageable pageable
    );

    Page<Claim> findAllByInsurerIdAndStatus(
        Long insurerId,
        ClaimStatus status,
        Pageable pageable
    );

    Page<Claim> findAllByStatus(
        ClaimStatus status,
        Pageable pageable
    );

    List<Claim> findAllByPolicy_IdOrderByCreatedAtDesc(
        Long policyId
    );

}
