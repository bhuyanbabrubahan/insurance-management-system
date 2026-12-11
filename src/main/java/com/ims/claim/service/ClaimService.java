
package com.ims.claim.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.ims.claim.dto.ClaimCreateRequest;
import com.ims.claim.dto.ClaimDecisionRequest;
import com.ims.claim.dto.ClaimResponse;
import com.ims.claim.dto.ClaimSettlementRequest;
import com.ims.claim.enums.ClaimStatus;

public interface ClaimService {

    ClaimResponse create(ClaimCreateRequest request);

    ClaimResponse getById(Long claimId);

    Page<ClaimResponse> search(
        ClaimStatus status,
        Pageable pageable
    );

    List<ClaimResponse> getPolicyClaims(Long policyId);

    ClaimResponse startReview(Long claimId);

    ClaimResponse decide(
        Long claimId,
        ClaimDecisionRequest request
    );

    ClaimResponse settle(
        Long claimId,
        ClaimSettlementRequest request
    );
}
