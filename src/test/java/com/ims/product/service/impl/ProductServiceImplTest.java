package com.ims.product.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.Optional;


import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import com.ims.product.dto.response.ProductPageResponse;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ims.common.exception.DuplicateResourceException;
import com.ims.common.exception.ResourceNotFoundException;

import com.ims.insurer.entity.Insurer;
import com.ims.insurer.enums.InsurerStatus;
import com.ims.insurer.repository.InsurerRepository;

import com.ims.product.dto.request.ProductRequest;
import com.ims.product.dto.request.ProductUpdateRequest;
import com.ims.product.dto.response.ProductResponse;
import com.ims.product.entity.InsuranceProduct;
import com.ims.product.enums.ProductCategory;
import com.ims.product.enums.ProductStatus;
import com.ims.product.mapper.ProductMapper;
import com.ims.product.repository.ProductRepository;
import com.ims.product.service.ProductAuditService;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private InsurerRepository insurerRepository;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private ProductAuditService productAuditService;
    
    @InjectMocks
    private ProductServiceImpl productService;

    private Insurer insurer;

    private ProductRequest request;

    @BeforeEach
    void setUp() {

        insurer = new Insurer();

        insurer.setId(1L);
        insurer.setCompanyName("ABC Insurance Limited");
        insurer.setStatus(InsurerStatus.ACTIVE);

        request = new ProductRequest(
            "Motor Insurance",
            "MOTOR-001",
            "MOTOR",
            "Vehicle insurance coverage",
            LocalDate.of(2027, 1, 1),
            LocalDate.of(2027, 12, 31)
        );
    }

    @Test
    void shouldRegisterProductSuccessfully() {

        InsuranceProduct product =
            new InsuranceProduct();

        product.setId(1L);
        product.setInsurer(insurer);
        product.setProductName("Motor Insurance");
        product.setProductCode("MOTOR-001");
        product.setProductCategory(ProductCategory.MOTOR);
        product.setStatus(ProductStatus.DRAFT);
        product.setEffectiveFrom(request.effectiveFrom());
        product.setEffectiveTo(request.effectiveTo());

        ProductResponse expectedResponse =
            new ProductResponse(
                1L,
                1L,
                "ABC Insurance Limited",
                "Motor Insurance",
                "MOTOR-001",
                ProductCategory.MOTOR,
                "Vehicle insurance coverage",
                request.effectiveFrom(),
                request.effectiveTo(),
                ProductStatus.DRAFT,
                null,
                null
            );

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        when(productRepository
                .existsByInsurer_IdAndProductCode(
                    1L,
                    "MOTOR-001"
                ))
            .thenReturn(false);

        when(productMapper.toEntity(request, insurer))
            .thenReturn(product);

        when(productRepository.save(product))
            .thenReturn(product);

        when(productMapper.toResponse(product))
            .thenReturn(expectedResponse);

        ProductResponse response =
            productService.registerProduct(1L, request);

        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals("MOTOR-001", response.productCode());
        assertEquals(ProductStatus.DRAFT, response.status());

        verify(productRepository).save(product);
    }

    @Test
    void shouldThrowExceptionWhenInsurerNotFound() {

        when(insurerRepository.findById(999L))
            .thenReturn(Optional.empty());

        assertThrows(
            ResourceNotFoundException.class,
            () -> productService.registerProduct(999L, request)
        );

        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldRejectInactiveInsurer() {

        insurer.setStatus(InsurerStatus.PENDING_VERIFICATION);

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        assertThrows(
            IllegalArgumentException.class,
            () -> productService.registerProduct(1L, request)
        );

        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldRejectDuplicateProductCode() {

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        when(productRepository
                .existsByInsurer_IdAndProductCode(
                    1L,
                    "MOTOR-001"
                ))
            .thenReturn(true);

        assertThrows(
            DuplicateResourceException.class,
            () -> productService.registerProduct(1L, request)
        );

        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldRejectInvalidDateRange() {

        ProductRequest invalidRequest =
            new ProductRequest(
                "Motor Insurance",
                "MOTOR-002",
                "MOTOR",
                "Vehicle insurance",
                LocalDate.of(2027, 12, 31),
                LocalDate.of(2027, 1, 1)
            );

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        when(productRepository
                .existsByInsurer_IdAndProductCode(
                    1L,
                    "MOTOR-002"
                ))
            .thenReturn(false);

        assertThrows(
            IllegalArgumentException.class,
            () -> productService.registerProduct(
                1L,
                invalidRequest
            )
        );

        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldRejectInvalidProductCode() {

        ProductRequest invalidRequest =
            new ProductRequest(
                "Motor Insurance",
                "MO",
                "MOTOR",
                "Vehicle insurance",
                LocalDate.of(2027, 1, 1),
                LocalDate.of(2027, 12, 31)
            );

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        assertThrows(
            IllegalArgumentException.class,
            () -> productService.registerProduct(
                1L,
                invalidRequest
            )
        );

        verify(productRepository, never()).save(any());
    }
    

    // ==========================================
    // IMS-302 PRODUCT LISTING TESTS
    // ==========================================

    @Test
    void shouldReturnProductsWithPaginationAndSorting() {

        // Arrange
        InsuranceProduct product = new InsuranceProduct();
        product.setId(1L);
        product.setInsurer(insurer);
        product.setProductName("Motor Insurance");
        product.setProductCode("MOTOR-001");
        product.setProductCategory(ProductCategory.MOTOR);
        product.setStatus(ProductStatus.DRAFT);

        ProductResponse expectedResponse = new ProductResponse(
            1L,
            1L,
            "ABC Insurance Limited",
            "Motor Insurance",
            "MOTOR-001",
            ProductCategory.MOTOR,
            "Vehicle insurance coverage",
            LocalDate.of(2027, 1, 1),
            LocalDate.of(2027, 12, 31),
            ProductStatus.DRAFT,
            null,
            null
        );

        Pageable pageable = PageRequest.of(
            0,
            10,
            Sort.by(Sort.Direction.ASC, "productName")
        );

        Page<InsuranceProduct> productPage =
            new PageImpl<>(
                List.of(product),
                pageable,
                1
            );

        when(insurerRepository.existsById(1L))
            .thenReturn(true);

        when(productRepository.findAllByInsurer_Id(
            1L,
            pageable
        )).thenReturn(productPage);

        when(productMapper.toResponse(product))
            .thenReturn(expectedResponse);

        // Act
        ProductPageResponse response =
            productService.getProductsByInsurer(
                1L,
                0,
                10,
                "productName",
                "asc"
            );

        // Assert
        assertNotNull(response);
        assertEquals(1, response.content().size());
        assertEquals(1L, response.totalElements());
        assertEquals(1, response.totalPages());
        assertEquals(0, response.pageNumber());
        assertEquals(10, response.pageSize());
        assertTrue(response.last());

        assertEquals(
            "Motor Insurance",
            response.content().get(0).productName()
        );

        verify(productRepository).findAllByInsurer_Id(
            1L,
            pageable
        );
    }

    @Test
    void shouldReturnEmptyPageWhenNoProductsExist() {

        // Arrange
        Pageable pageable = PageRequest.of(
            0,
            10,
            Sort.by(Sort.Direction.ASC, "productName")
        );

        when(insurerRepository.existsById(1L))
            .thenReturn(true);

        when(productRepository.findAllByInsurer_Id(
            1L,
            pageable
        )).thenReturn(Page.empty(pageable));

        // Act
        ProductPageResponse response =
            productService.getProductsByInsurer(
                1L,
                0,
                10,
                "productName",
                "asc"
            );

        // Assert
        assertNotNull(response);
        assertTrue(response.content().isEmpty());
        assertEquals(0, response.totalElements());
        assertEquals(0, response.totalPages());
        assertTrue(response.last());
    }

    @Test
    void shouldSupportDescendingSorting() {

        // Arrange
        Pageable pageable = PageRequest.of(
            0,
            10,
            Sort.by(Sort.Direction.DESC, "createdAt")
        );

        when(insurerRepository.existsById(1L))
            .thenReturn(true);

        when(productRepository.findAllByInsurer_Id(
            1L,
            pageable
        )).thenReturn(Page.empty(pageable));

        // Act
        ProductPageResponse response =
            productService.getProductsByInsurer(
                1L,
                0,
                10,
                "createdAt",
                "desc"
            );

        // Assert
        assertNotNull(response);

        verify(productRepository).findAllByInsurer_Id(
            1L,
            pageable
        );
    }

    @Test
    void shouldThrowExceptionWhenInsurerDoesNotExist() {

        when(insurerRepository.existsById(999L))
            .thenReturn(false);

        assertThrows(
            ResourceNotFoundException.class,
            () -> productService.getProductsByInsurer(
                999L,
                0,
                10,
                "productName",
                "asc"
            )
        );

        verify(productRepository, never())
            .findAllByInsurer_Id(
                anyLong(),
                any(Pageable.class)
            );
    }

    @Test
    void shouldRejectNegativePageNumber() {

        assertThrows(
            IllegalArgumentException.class,
            () -> productService.getProductsByInsurer(
                1L,
                -1,
                10,
                "productName",
                "asc"
            )
        );

        verifyNoInteractions(productRepository);
    }

    @Test
    void shouldRejectInvalidPageSize() {

        assertThrows(
            IllegalArgumentException.class,
            () -> productService.getProductsByInsurer(
                1L,
                0,
                101,
                "productName",
                "asc"
            )
        );

        verifyNoInteractions(productRepository);
    }

    @Test
    void shouldRejectZeroPageSize() {

        assertThrows(
            IllegalArgumentException.class,
            () -> productService.getProductsByInsurer(
                1L,
                0,
                0,
                "productName",
                "asc"
            )
        );

        verifyNoInteractions(productRepository);
    }

    @Test
    void shouldRejectInvalidSortField() {

        assertThrows(
            IllegalArgumentException.class,
            () -> productService.getProductsByInsurer(
                1L,
                0,
                10,
                "password",
                "asc"
            )
        );

        verifyNoInteractions(productRepository);
    }

    @Test
    void shouldRejectInvalidSortDirection() {

        assertThrows(
            IllegalArgumentException.class,
            () -> productService.getProductsByInsurer(
                1L,
                0,
                10,
                "productName",
                "random"
            )
        );

        verifyNoInteractions(productRepository);
    }

    @Test
    void shouldRejectInvalidInsurerId() {

        assertThrows(
            IllegalArgumentException.class,
            () -> productService.getProductsByInsurer(
                0L,
                0,
                10,
                "productName",
                "asc"
            )
        );

        verifyNoInteractions(productRepository);
    }

    
    @Test
    void shouldSearchProductsWithAllFilters() {

        InsuranceProduct product = new InsuranceProduct();
        product.setId(1L);
        product.setInsurer(insurer);
        product.setProductName("Motor Insurance");
        product.setProductCode("MOTOR-001");
        product.setProductCategory(ProductCategory.MOTOR);
        product.setStatus(ProductStatus.DRAFT);

        ProductResponse expected = new ProductResponse(
            1L, 1L, "ABC Insurance Limited",
            "Motor Insurance", "MOTOR-001",
            ProductCategory.MOTOR, "Vehicle insurance coverage",
            LocalDate.of(2027, 1, 1),
            LocalDate.of(2027, 12, 31),
            ProductStatus.DRAFT, null, null
        );

        Pageable pageable = PageRequest.of(
            0, 10, Sort.by(Sort.Direction.ASC, "productName")
        );

        Page<InsuranceProduct> resultPage =
            new PageImpl<>(List.of(product), pageable, 1);

        when(insurerRepository.existsById(1L)).thenReturn(true);

        when(productRepository.findAll(
            org.mockito.ArgumentMatchers.<Specification<InsuranceProduct>>any(),
            eq(pageable)
        )).thenReturn(resultPage);

        when(productMapper.toResponse(product)).thenReturn(expected);

        ProductPageResponse response = productService.searchProducts(
            1L,
            "Motor",
            "MOTOR",
            "MOTOR",
            "DRAFT",
            0,
            10,
            "productName",
            "asc"
        );

        assertEquals(1, response.content().size());
        assertEquals(1L, response.totalElements());
        assertEquals("Motor Insurance",
            response.content().get(0).productName());

        verify(productRepository).findAll(
            org.mockito.ArgumentMatchers.<Specification<InsuranceProduct>>any(),
            eq(pageable)
        );
    }

    @Test
    void shouldSearchProductsWithoutOptionalFilters() {

        Pageable pageable = PageRequest.of(
            0, 10, Sort.by(Sort.Direction.ASC, "productName")
        );

        when(productRepository.findAll(
            org.mockito.ArgumentMatchers.<Specification<InsuranceProduct>>any(),
            eq(pageable)
        )).thenReturn(Page.empty(pageable));

        ProductPageResponse response = productService.searchProducts(
            null,
            null,
            null,
            null,
            null,
            0,
            10,
            "productName",
            "asc"
        );

        assertNotNull(response);
        assertTrue(response.content().isEmpty());
        assertEquals(0, response.totalElements());
    }

    @Test
    void shouldRejectInvalidProductCategory() {

        assertThrows(
            IllegalArgumentException.class,
            () -> productService.searchProducts(
                null, null, null, "AUTO", null,
                0, 10, "productName", "asc"
            )
        );

        verifyNoInteractions(productRepository);
    }

    @Test
    void shouldRejectInvalidProductStatus() {

        assertThrows(
            IllegalArgumentException.class,
            () -> productService.searchProducts(
                null, null, null, null, "UNKNOWN",
                0, 10, "productName", "asc"
            )
        );

        verifyNoInteractions(productRepository);
    }

    @Test
    void shouldRejectInvalidInsurerInGlobalSearch() {

        when(insurerRepository.existsById(999L)).thenReturn(false);

        assertThrows(
            ResourceNotFoundException.class,
            () -> productService.searchProducts(
                999L, null, null, null, null,
                0, 10, "productName", "asc"
            )
        );

        verifyNoInteractions(productRepository);
    }
    
    @Test
    void shouldUpdateProductSuccessfully() {

        InsuranceProduct product = new InsuranceProduct();
        product.setId(1L);
        product.setInsurer(insurer);
        product.setProductName("Motor Insurance");
        product.setProductCode("MOTOR-001");
        product.setProductCategory(ProductCategory.MOTOR);
        product.setDescription("Old description");
        product.setEffectiveFrom(LocalDate.of(2027, 1, 1));
        product.setEffectiveTo(LocalDate.of(2027, 12, 31));
        product.setStatus(ProductStatus.DRAFT);

        ProductUpdateRequest updateRequest = new ProductUpdateRequest(
            "Motor Insurance Updated",
            "MOTOR-NEW",
            "MOTOR",
            "Updated vehicle insurance",
            LocalDate.of(2027, 1, 1),
            LocalDate.of(2027, 12, 31)
        );

        when(productRepository.findByIdAndInsurer_Id(1L, 1L))
            .thenReturn(Optional.of(product));

        when(productRepository
            .existsByInsurer_IdAndProductCodeAndIdNot(
                1L, "MOTOR-NEW", 1L
            )).thenReturn(false);

        when(productRepository.save(product)).thenReturn(product);

        when(productMapper.toResponse(product))
            .thenReturn(createProductResponse());

        ProductResponse response = productService.updateProduct(
            1L, 1L, updateRequest
        );

        assertNotNull(response);
        assertEquals("Motor Insurance Updated", product.getProductName());
        assertEquals("MOTOR-NEW", product.getProductCode());
        assertEquals(ProductCategory.MOTOR, product.getProductCategory());

        // Ownership and lifecycle status must remain unchanged
        assertEquals(1L, product.getInsurer().getId());
        assertEquals(ProductStatus.DRAFT, product.getStatus());

        verify(productRepository).save(product);
    }

    @Test
    void shouldThrowExceptionWhenProductNotFoundForInsurer() {

        when(productRepository.findByIdAndInsurer_Id(999L, 1L))
            .thenReturn(Optional.empty());

        ProductUpdateRequest updateRequest = new ProductUpdateRequest(
            "Motor Updated", "MOTOR-002", "MOTOR", "Description",
            LocalDate.of(2027, 1, 1),
            LocalDate.of(2027, 12, 31)
        );

        assertThrows(
            ResourceNotFoundException.class,
            () -> productService.updateProduct(1L, 999L, updateRequest)
        );

        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldRejectDuplicateProductCodeDuringUpdate() {

        InsuranceProduct product = new InsuranceProduct();
        product.setId(1L);
        product.setInsurer(insurer);
        product.setProductCode("MOTOR-001");
        product.setProductCategory(ProductCategory.MOTOR);
        product.setStatus(ProductStatus.DRAFT);

        when(productRepository.findByIdAndInsurer_Id(1L, 1L))
            .thenReturn(Optional.of(product));

        when(productRepository
            .existsByInsurer_IdAndProductCodeAndIdNot(
                1L, "MOTOR-002", 1L
            )).thenReturn(true);

        ProductUpdateRequest updateRequest = new ProductUpdateRequest(
            "Motor Updated", "MOTOR-002", "MOTOR", "Description",
            LocalDate.of(2027, 1, 1),
            LocalDate.of(2027, 12, 31)
        );

        assertThrows(
            DuplicateResourceException.class,
            () -> productService.updateProduct(1L, 1L, updateRequest)
        );

        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldRejectInvalidDateRangeDuringUpdate() {

        InsuranceProduct product = new InsuranceProduct();
        product.setId(1L);
        product.setInsurer(insurer);
        product.setProductCategory(ProductCategory.MOTOR);
        product.setStatus(ProductStatus.DRAFT);

        when(productRepository.findByIdAndInsurer_Id(1L, 1L))
            .thenReturn(Optional.of(product));

        when(productRepository
            .existsByInsurer_IdAndProductCodeAndIdNot(
                1L, "MOTOR-002", 1L
            )).thenReturn(false);

        ProductUpdateRequest updateRequest = new ProductUpdateRequest(
            "Motor Updated", "MOTOR-002", "MOTOR", "Description",
            LocalDate.of(2027, 12, 31),
            LocalDate.of(2027, 1, 1)
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> productService.updateProduct(1L, 1L, updateRequest)
        );

        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldRejectInvalidProductCodeDuringUpdate() {

        InsuranceProduct product = new InsuranceProduct();
        product.setId(1L);
        product.setInsurer(insurer);
        product.setProductCategory(ProductCategory.MOTOR);
        product.setStatus(ProductStatus.DRAFT);

        when(productRepository.findByIdAndInsurer_Id(1L, 1L))
            .thenReturn(Optional.of(product));

        ProductUpdateRequest updateRequest = new ProductUpdateRequest(
            "Motor Updated", "MO@", "MOTOR", "Description",
            LocalDate.of(2027, 1, 1),
            LocalDate.of(2027, 12, 31)
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> productService.updateProduct(1L, 1L, updateRequest)
        );

        verify(productRepository, never()).save(any());
    }
    
    private ProductResponse createProductResponse() {

        return new ProductResponse(
            1L,
            1L,
            "ABC Insurance Limited",
            "Motor Insurance Updated",
            "MOTOR-NEW",
            ProductCategory.MOTOR,
            "Updated vehicle insurance",
            LocalDate.of(2027, 1, 1),
            LocalDate.of(2027, 12, 31),
            ProductStatus.DRAFT,
            null,
            null
        );
    }
    
}