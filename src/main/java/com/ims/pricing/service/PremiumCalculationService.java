package com.ims.pricing.service;

import com.ims.pricing.dto.PlanPricingConfigRequest;
import com.ims.pricing.dto.PremiumCalculationRequest;
import com.ims.pricing.dto.PremiumQuoteResponse;

public interface PremiumCalculationService {

    void configurePlanPricing(
        Long planId,
        PlanPricingConfigRequest request
    );

    PremiumQuoteResponse calculate(
        PremiumCalculationRequest request
    );
}