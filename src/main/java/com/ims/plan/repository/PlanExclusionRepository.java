
package com.ims.plan.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ims.plan.entity.PlanExclusion;

public interface PlanExclusionRepository
        extends JpaRepository<PlanExclusion, Long> {

    List<PlanExclusion> findAllByCoverage_Id(Long coverageId);

    Optional<PlanExclusion> findByIdAndCoverage_Id(
        Long id,
        Long coverageId
    );

    boolean existsByCoverage_IdAndExclusionCode(
        Long coverageId,
        String exclusionCode
    );

    boolean existsByCoverage_IdAndExclusionCodeAndIdNot(
        Long coverageId,
        String exclusionCode,
        Long exclusionId
    );
}
