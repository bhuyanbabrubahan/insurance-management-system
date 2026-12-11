package com.ims.plan.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.ims.plan.entity.InsurancePlan;
import com.ims.plan.enums.PlanStatus;

public interface PlanRepository
        extends JpaRepository<InsurancePlan, Long>,
                JpaSpecificationExecutor<InsurancePlan> {

    boolean existsByProduct_IdAndPlanCode(
        Long productId,
        String planCode
    );

    boolean existsByProduct_IdAndPlanCodeAndIdNot(
        Long productId,
        String planCode,
        Long planId
    );

    Optional<InsurancePlan> findByIdAndProduct_Id(
        Long planId,
        Long productId
    );
    
    Page<InsurancePlan> findAllByStatus(
    	    PlanStatus status,
    	    Pageable pageable
    	);
}