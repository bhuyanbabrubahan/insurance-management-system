package com.ims.pricing.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ims.pricing.entity.PlanPricingConfiguration;

public interface PlanPricingConfigurationRepository
        extends JpaRepository<PlanPricingConfiguration, Long> {

    Optional<PlanPricingConfiguration> findByPlan_Id(Long planId);
}