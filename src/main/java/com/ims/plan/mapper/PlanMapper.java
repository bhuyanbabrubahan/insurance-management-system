package com.ims.plan.mapper;

import org.springframework.stereotype.Component;

import com.ims.plan.dto.PlanResponse;
import com.ims.plan.entity.InsurancePlan;

@Component
public class PlanMapper {

    public PlanResponse response(InsurancePlan plan) {

        return new PlanResponse(
            plan.getId(),
            plan.getProduct().getId(),
            plan.getPlanCode(),
            plan.getPlanName(),
            plan.getDescription(),
            plan.getStatus(),
            plan.getBasePremium(),
            plan.getPremiumFrequency(),
            plan.getMinEntryAge(),
            plan.getMaxEntryAge(),
            plan.getMinSumInsured(),
            plan.getMaxSumInsured(),
            plan.getEligibilityCriteria(),
            plan.getCreatedAt(),
            plan.getUpdatedAt(),
            plan.getSubmittedAt(),
            plan.getDecisionAt(),
            plan.getDecisionRemarks(),
            plan.getActivatedAt()
        );
    }
}