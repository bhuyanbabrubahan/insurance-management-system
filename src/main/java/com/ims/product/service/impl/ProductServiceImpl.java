package com.ims.product.service.impl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ims.common.exception.DuplicateResourceException;
import com.ims.common.exception.ResourceNotFoundException;
import com.ims.insurer.entity.Insurer;
import com.ims.insurer.enums.InsurerStatus;
import com.ims.insurer.repository.InsurerRepository;
import com.ims.product.dto.request.ProductRequest;
import com.ims.product.dto.request.ProductUpdateRequest;
import com.ims.product.dto.response.ProductPageResponse;
import com.ims.product.dto.response.ProductResponse;
import com.ims.product.entity.InsuranceProduct;
import com.ims.product.enums.ProductAuditAction;
import com.ims.product.enums.ProductCategory;
import com.ims.product.enums.ProductStatus;
import com.ims.product.mapper.ProductMapper;
import com.ims.product.repository.ProductRepository;
import com.ims.product.service.ProductAuditService;
import com.ims.product.service.ProductService;
import com.ims.product.specification.ProductSpecification;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;

    private final InsurerRepository insurerRepository;

    private final ProductMapper productMapper;
    
    private final ProductAuditService productAuditService;

    @Override
    @Transactional
    public ProductResponse registerProduct(
            Long insurerId,
            ProductRequest request) {

        // Step 1: Validate insurer ID
        if (insurerId == null || insurerId <= 0) {
            throw new IllegalArgumentException(
                "Invalid insurer ID"
            );
        }

        // Step 2: Find insurer
        Insurer insurer = insurerRepository.findById(insurerId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "Insurer not found with ID: " + insurerId
                )
            );

        // Step 3: Check insurer status
        if (insurer.getStatus() != InsurerStatus.ACTIVE) {
            throw new IllegalArgumentException(
                "Only active insurers can register products"
            );
        }

        // Step 4: Normalize product code
        String productCode = request.productCode()
            .trim()
            .toUpperCase(Locale.ROOT);

        // Step 5: Validate product code format
        if (!productCode.matches(
                "^[A-Z0-9][A-Z0-9_-]{2,49}$")) {

            throw new IllegalArgumentException(
                "Product code must contain 3 to 50 "
                + "characters using A-Z, 0-9, _ or -"
            );
        }

        // Step 6: Check duplicate product code
        boolean duplicate =
            productRepository
                .existsByInsurer_IdAndProductCode(
                    insurerId,
                    productCode
                );

        if (duplicate) {
            throw new DuplicateResourceException(
                "Product code already exists for this insurer: "
                    + productCode
            );
        }

        // Step 7: Validate effective dates
        if (!request.effectiveFrom()
                .isBefore(request.effectiveTo())
                && !request.effectiveFrom()
                .isEqual(request.effectiveTo())) {

            throw new IllegalArgumentException(
                "Effective from date cannot be after effective to date"
            );
        }

        // Step 8: Convert request into entity
        InsuranceProduct product =
            productMapper.toEntity(request, insurer);

        product.setProductCode(productCode);

        // Step 9: Save product
        InsuranceProduct savedProduct =
            productRepository.save(product);
        
        // IMS-307: Product creation audit
        productAuditService.record(
                savedProduct,
                ProductAuditAction.PRODUCT_CREATED,
                "Product created",
                null,
                Map.of(
                        "productCode", savedProduct.getProductCode(),
                        "productName", savedProduct.getProductName(),
                        "status", savedProduct.getStatus().name()
                )
        );
        
        // Step 10: Convert entity into response
        return productMapper.toResponse(savedProduct);
    }
    
    
	
	@Override
	public ProductPageResponse getProductsByInsurer(
	        Long insurerId,
	        int page,
	        int size,
	        String sortBy,
	        String direction) {
	
	    // 1. Validate insurer ID
	    if (insurerId == null || insurerId <= 0) {
	        throw new IllegalArgumentException(
	            "Invalid insurer ID"
	        );
	    }
	
	    // 2. Validate pagination
	    if (page < 0) {
	        throw new IllegalArgumentException(
	            "Page number cannot be negative"
	        );
	    }
	
	    if (size < 1 || size > 100) {
	        throw new IllegalArgumentException(
	            "Page size must be between 1 and 100"
	        );
	    }
	
	    // 3. Validate sorting field
	    List<String> allowedFields = List.of(
	        "id",
	        "productName",
	        "productCode",
	        "productCategory",
	        "status",
	        "createdAt"
	    );
	
	    if (sortBy == null || !allowedFields.contains(sortBy)) {
	        throw new IllegalArgumentException(
	            "Invalid product sort field"
	        );
	    }
	
	    // 4. Validate sorting direction
	    if (direction == null ||
	            !(direction.equalsIgnoreCase("asc")
	              || direction.equalsIgnoreCase("desc"))) {
	
	        throw new IllegalArgumentException(
	            "Direction must be asc or desc"
	        );
	    }
	
	    // 5. Check insurer exists
	    if (!insurerRepository.existsById(insurerId)) {
	        throw new ResourceNotFoundException(
	            "Insurer not found with ID: " + insurerId
	        );
	    }
	
	    // 6. Create sorting
	    Sort.Direction sortDirection =
	        direction.equalsIgnoreCase("asc")
	            ? Sort.Direction.ASC
	            : Sort.Direction.DESC;
	
	    Pageable pageable = PageRequest.of(
	        page,
	        size,
	        Sort.by(sortDirection, sortBy)
	    );
	
	    // 7. Fetch insurer-specific products
	    Page<InsuranceProduct> productPage =
	        productRepository.findAllByInsurer_Id(
	            insurerId,
	            pageable
	        );
	
	    // 8. Convert entities to DTOs
	    List<ProductResponse> products =
	        productPage.getContent()
	            .stream()
	            .map(productMapper::toResponse)
	            .toList();
	
	    // 9. Return pagination response
	    return new ProductPageResponse(
	        products,
	        productPage.getNumber(),
	        productPage.getSize(),
	        productPage.getTotalElements(),
	        productPage.getTotalPages(),
	        productPage.isLast()
	    );
	}
	

	
	@Override
	public ProductPageResponse searchProducts(
	        Long insurerId,
	        String productName,
	        String productCode,
	        String category,
	        String status,
	        int page,
	        int size,
	        String sortBy,
	        String direction) {
	
	    // Step 1: Validate insurer filter
	    if (insurerId != null) {
	
	        if (insurerId <= 0) {
	            throw new IllegalArgumentException(
	                "Invalid insurer ID"
	            );
	        }
	
	        if (!insurerRepository.existsById(insurerId)) {
	            throw new ResourceNotFoundException(
	                "Insurer not found with ID: " + insurerId
	            );
	        }
	    }
	
	    // Step 2: Validate pagination
	    if (page < 0) {
	        throw new IllegalArgumentException(
	            "Page number cannot be negative"
	        );
	    }
	
	    if (size < 1 || size > 100) {
	        throw new IllegalArgumentException(
	            "Page size must be between 1 and 100"
	        );
	    }
	
	    // Step 3: Validate sorting field
	    List<String> allowedFields = List.of(
	        "id",
	        "productName",
	        "productCode",
	        "productCategory",
	        "status",
	        "createdAt"
	    );
	
	    if (sortBy == null || !allowedFields.contains(sortBy)) {
	        throw new IllegalArgumentException(
	            "Invalid product sort field"
	        );
	    }
	
	    // Step 4: Validate sorting direction
	    if (direction == null ||
	            !(direction.equalsIgnoreCase("asc")
	              || direction.equalsIgnoreCase("desc"))) {
	
	        throw new IllegalArgumentException(
	            "Direction must be asc or desc"
	        );
	    }
	
	    // Step 5: Validate category and status BEFORE query
	    validateCategoryAndStatus(category, status);
	
	    // Step 6: Create sorting
	    Sort.Direction sortDirection =
	        direction.equalsIgnoreCase("asc")
	            ? Sort.Direction.ASC
	            : Sort.Direction.DESC;
	
	    // Step 7: Create pageable
	    Pageable pageable = PageRequest.of(
	        page,
	        size,
	        Sort.by(sortDirection, sortBy)
	    );
	
	    // Step 8: Build dynamic specification
	    Specification<InsuranceProduct> specification =
	        ProductSpecification.withFilters(
	            insurerId,
	            productName,
	            productCode,
	            category,
	            status
	        );
	
	    // Step 9: Execute search query
	    Page<InsuranceProduct> productPage =
	        productRepository.findAll(specification, pageable);
	
	    // Step 10: Convert entities to DTOs
	    List<ProductResponse> products =
	        productPage.getContent()
	            .stream()
	            .map(productMapper::toResponse)
	            .toList();
	
	    // Step 11: Return paginated response
	    return new ProductPageResponse(
	        products,
	        productPage.getNumber(),
	        productPage.getSize(),
	        productPage.getTotalElements(),
	        productPage.getTotalPages(),
	        productPage.isLast()
	    );
	}

	

	private void validateCategoryAndStatus(
	        String category,
	        String status) {
	
	    // Validate product category
	    if (category != null && !category.trim().isEmpty()) {
	
	        try {
	            ProductCategory.valueOf(
	                category.trim().toUpperCase(Locale.ROOT)
	            );
	
	        } catch (IllegalArgumentException ex) {
	
	            throw new IllegalArgumentException(
	                "Invalid product category"
	            );
	        }
	    }
	
	    // Validate product status
	    if (status != null && !status.trim().isEmpty()) {
	
	        try {
	            ProductStatus.valueOf(
	                status.trim().toUpperCase(Locale.ROOT)
	            );
	
	        } catch (IllegalArgumentException ex) {
	
	            throw new IllegalArgumentException(
	                "Invalid product status"
	            );
	        }
	    }
	}

	

	@Override
	@Transactional
	public ProductResponse updateProduct(
	        Long insurerId,
	        Long productId,
	        ProductUpdateRequest request) {
	
	    // Validate IDs
	    if (insurerId == null || insurerId <= 0) {
	        throw new IllegalArgumentException("Invalid insurer ID");
	    }
	
	    if (productId == null || productId <= 0) {
	        throw new IllegalArgumentException("Invalid product ID");
	    }
	
	    // Find product only under the requested insurer
	    InsuranceProduct product =
	        productRepository.findByIdAndInsurer_Id(productId, insurerId)
	            .orElseThrow(() ->
	                new ResourceNotFoundException(
	                    "Product not found with ID: " + productId
	                    + " for insurer ID: " + insurerId
	                )
	            );
	
	    // Capture old values before updating
	    Map<String, Object> oldValues = new LinkedHashMap<>();
	
	    oldValues.put("productName", product.getProductName());
	    oldValues.put("productCode", product.getProductCode());
	    oldValues.put(
	        "productCategory",
	        product.getProductCategory().name()
	    );
	    oldValues.put("effectiveFrom", product.getEffectiveFrom());
	    oldValues.put("effectiveTo", product.getEffectiveTo());
	
	    // Normalize code
	    String productCode = request.productCode()
	        .trim()
	        .toUpperCase(Locale.ROOT);
	
	    // Validate code format
	    if (!productCode.matches("^[A-Z0-9][A-Z0-9_-]{2,49}$")) {
	        throw new IllegalArgumentException(
	            "Product code must contain 3 to 50 "
	            + "characters using A-Z, 0-9, _ or -"
	        );
	    }
	
	    // Check duplicate code, excluding current product
	    boolean duplicate =
	        productRepository.existsByInsurer_IdAndProductCodeAndIdNot(
	            insurerId,
	            productCode,
	            productId
	        );
	
	    if (duplicate) {
	        throw new DuplicateResourceException(
	            "Product code already exists for this insurer: "
	            + productCode
	        );
	    }
	
	    // Validate effective dates
	    if (request.effectiveFrom().isAfter(request.effectiveTo())) {
	        throw new IllegalArgumentException(
	            "Effective from date cannot be after effective to date"
	        );
	    }
	
	    // Validate and convert category
	    ProductCategory category;
	
	    try {
	        category = ProductCategory.valueOf(
	            request.productCategory().trim().toUpperCase(Locale.ROOT)
	        );
	    } catch (IllegalArgumentException ex) {
	        throw new IllegalArgumentException(
	            "Invalid product category"
	        );
	    }
	
	    // Update editable fields only
	    product.setProductName(request.productName().trim());
	    product.setProductCode(productCode);
	    product.setProductCategory(category);
	    product.setDescription(
	        request.description() == null
	            ? null
	            : request.description().trim()
	    );
	    product.setEffectiveFrom(request.effectiveFrom());
	    product.setEffectiveTo(request.effectiveTo());
	
	    // Do not modify insurer or status
	    InsuranceProduct updatedProduct =
	        productRepository.save(product);
	
	    // Capture new values after updating
	    Map<String, Object> newValues = new LinkedHashMap<>();
	
	    newValues.put("productName", updatedProduct.getProductName());
	    newValues.put("productCode", updatedProduct.getProductCode());
	    newValues.put(
	        "productCategory",
	        updatedProduct.getProductCategory().name()
	    );
	    newValues.put("effectiveFrom", updatedProduct.getEffectiveFrom());
	    newValues.put("effectiveTo", updatedProduct.getEffectiveTo());
	
	    // IMS-307: Record product update audit
	    productAuditService.record(
	        updatedProduct,
	        ProductAuditAction.PRODUCT_UPDATED,
	        "Product profile updated",
	        oldValues,
	        newValues
	    );
	
	    return productMapper.toResponse(updatedProduct);
	}

	
	

}