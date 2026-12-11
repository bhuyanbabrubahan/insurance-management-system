package com.ims.renewal.service;

import java.util.List;

import com.ims.renewal.dto.PolicyRenewalResponse;
import com.ims.renewal.dto.RenewalEligibilityResponse;

public interface PolicyRenewalService {

    RenewalEligibilityResponse checkEligibility(Long policyId);

    PolicyRenewalResponse createRenewalQuote(Long policyId);

    PolicyRenewalResponse confirmRenewal(Long renewalId);

    List<PolicyRenewalResponse> getRenewalHistory(Long policyId);

    PolicyRenewalResponse getRenewal(Long renewalId);

    void completeRenewalAfterPayment(Long renewedPolicyId);
}