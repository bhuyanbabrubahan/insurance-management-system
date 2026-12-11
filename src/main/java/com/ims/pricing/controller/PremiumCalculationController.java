package com.ims.pricing.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.ims.common.response.ApiResponse;
import com.ims.pricing.dto.PlanPricingConfigRequest;
import com.ims.pricing.dto.PremiumCalculationRequest;
import com.ims.pricing.dto.PremiumQuoteResponse;
import com.ims.pricing.service.PremiumCalculationService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PremiumCalculationController {

    private final PremiumCalculationService premiumService;

    @PutMapping("/plans/{planId}/pricing-config")
    public ResponseEntity<ApiResponse<Void>> configurePricing(
            @PathVariable Long planId,
            @Valid @RequestBody PlanPricingConfigRequest request) {

        premiumService.configurePlanPricing(planId, request);

        return ResponseEntity.ok(
            ApiResponse.success(
                "Plan pricing configuration saved successfully",
                null
            )
        );
    }

    @PostMapping("/premium-calculations")
    public ResponseEntity<ApiResponse<PremiumQuoteResponse>> calculate(
            @Valid @RequestBody PremiumCalculationRequest request) {

        PremiumQuoteResponse response =
            premiumService.calculate(request);

        return ResponseEntity.ok(
            ApiResponse.success(
                "Premium calculated successfully",
                response
            )
        );
    }
}