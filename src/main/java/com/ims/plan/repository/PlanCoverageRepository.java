
package com.ims.plan.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ims.plan.entity.PlanCoverage;

public interface PlanCoverageRepository
        extends JpaRepository<PlanCoverage, Long> {

    List<PlanCoverage> findAllByPlan_Id(Long planId);

    Optional<PlanCoverage> findByIdAndPlan_Id(Long id, Long planId);

    boolean existsByPlan_IdAndCoverageCode(
        Long planId,
        String coverageCode
    );

    boolean existsByPlan_IdAndCoverageCodeAndIdNot(
        Long planId,
        String coverageCode,
        Long coverageId
    );
}
