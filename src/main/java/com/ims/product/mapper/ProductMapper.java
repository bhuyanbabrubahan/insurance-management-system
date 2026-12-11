package com.ims.product.mapper;

import org.springframework.stereotype.Component;

import com.ims.insurer.entity.Insurer;
import com.ims.product.dto.request.ProductRequest;
import com.ims.product.dto.response.ProductResponse;
import com.ims.product.entity.InsuranceProduct;
import com.ims.product.enums.ProductCategory;
import com.ims.product.enums.ProductStatus;

@Component
public class ProductMapper {

    public InsuranceProduct toEntity(
            ProductRequest request,
            Insurer insurer) {

        InsuranceProduct product = new InsuranceProduct();

        product.setInsurer(insurer);

        product.setProductName(
            request.productName().trim()
        );

        product.setProductCode(
            request.productCode().trim().toUpperCase()
        );

        product.setProductCategory(
            ProductCategory.valueOf(
                request.productCategory()
            )
        );

        product.setDescription(
            request.description() == null
                ? null
                : request.description().trim()
        );

        product.setEffectiveFrom(
            request.effectiveFrom()
        );

        product.setEffectiveTo(
            request.effectiveTo()
        );

        product.setStatus(ProductStatus.DRAFT);

        return product;
    }

    public ProductResponse toResponse(
            InsuranceProduct product) {

        return new ProductResponse(

            product.getId(),

            product.getInsurer().getId(),

            product.getInsurer().getCompanyName(),

            product.getProductName(),

            product.getProductCode(),

            product.getProductCategory(),

            product.getDescription(),

            product.getEffectiveFrom(),

            product.getEffectiveTo(),

            product.getStatus(),

            product.getCreatedAt(),

            product.getUpdatedAt()
        );
    }
}