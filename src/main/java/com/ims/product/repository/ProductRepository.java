package com.ims.product.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.ims.product.entity.InsuranceProduct;
import com.ims.product.enums.ProductStatus;

public interface ProductRepository
        extends JpaRepository<InsuranceProduct, Long>, JpaSpecificationExecutor<InsuranceProduct> {

    boolean existsByInsurer_IdAndProductCode(
        Long insurerId,
        String productCode
    );
    
    Page<InsuranceProduct> findAllByInsurer_Id(
    	    Long insurerId,
    	    Pageable pageable
    );
    
    // IMS-304: duplicate code check, excluding current product
    boolean existsByInsurer_IdAndProductCodeAndIdNot(
        Long insurerId,
        String productCode,
        Long productId
    );

    // IMS-304: product must belong to requested insurer
    Optional<InsuranceProduct> findByIdAndInsurer_Id(
        Long productId,
        Long insurerId
    );
    
    List<InsuranceProduct> findByStatusOrderBySubmittedAtAsc(
            ProductStatus status
    );
    
}