
package com.ims.product.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.common.storage.FileStorageService;
import com.ims.insurer.validation.InsurerDocumentValidator;
import com.ims.product.dto.response.ProductDocumentDownload;
import com.ims.product.dto.response.ProductDocumentResponse;
import com.ims.product.entity.InsuranceProduct;
import com.ims.product.entity.ProductDocument;
import com.ims.product.enums.ProductAuditAction;
import com.ims.product.enums.ProductDocumentType;
import com.ims.product.mapper.ProductDocumentMapper;
import com.ims.product.repository.ProductDocumentRepository;
import com.ims.product.repository.ProductRepository;
import com.ims.product.service.ProductAuditService;

@ExtendWith(MockitoExtension.class)
class ProductDocumentServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductDocumentRepository documentRepository;

    @Mock
    private ProductDocumentMapper documentMapper;

    @Mock
    private InsurerDocumentValidator documentValidator;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private ProductAuditService productAuditService;
    
    @InjectMocks
    private ProductDocumentServiceImpl documentService;

    private InsuranceProduct product;

    private MockMultipartFile file;

    private static final Long INSURER_ID = 1L;
    private static final Long PRODUCT_ID = 10L;
    private static final Long DOCUMENT_ID = 100L;

    @BeforeEach
    void setUp() {

        product = new InsuranceProduct();
        product.setId(PRODUCT_ID);

        file = new MockMultipartFile(
                "file",
                "policy-wording.pdf",
                "application/pdf",
                "%PDF-1.7 test document".getBytes()
        );
    }

    @Test
    void shouldUploadProductDocumentSuccessfully() {

        when(productRepository.findByIdAndInsurer_Id(
                PRODUCT_ID, INSURER_ID
        )).thenReturn(Optional.of(product));

        when(documentValidator.validateAndGetExtension(file))
                .thenReturn("pdf");

        when(documentValidator.getContentType("pdf"))
                .thenReturn("application/pdf");

        when(fileStorageService.store(file, "pdf"))
                .thenReturn("unique-document-reference.pdf");

        when(documentRepository.save(any(ProductDocument.class)))
                .thenAnswer(invocation -> {
                    ProductDocument document =
                            invocation.getArgument(0);
                    document.setId(DOCUMENT_ID);
                    return document;
                });

        ProductDocumentResponse expected =
                new ProductDocumentResponse(
                        DOCUMENT_ID,
                        PRODUCT_ID,
                        ProductDocumentType.POLICY_WORDING,
                        "policy-wording.pdf",
                        "application/pdf",
                        (long) file.getSize(),
                        null,
                        null
                );

        when(documentMapper.toResponse(any(ProductDocument.class)))
                .thenReturn(expected);

        ProductDocumentResponse response =
                documentService.uploadDocument(
                        INSURER_ID,
                        PRODUCT_ID,
                        ProductDocumentType.POLICY_WORDING,
                        file
                );

        assertNotNull(response);
        assertEquals(DOCUMENT_ID, response.id());
        assertEquals(PRODUCT_ID, response.productId());

        verify(fileStorageService).store(file, "pdf");
        verify(documentRepository).save(any(ProductDocument.class));
        verify(documentMapper).toResponse(any(ProductDocument.class));
    }

    @Test
    void shouldThrowExceptionWhenProductDoesNotBelongToInsurer() {

        when(productRepository.findByIdAndInsurer_Id(
                PRODUCT_ID, INSURER_ID
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> documentService.uploadDocument(
                        INSURER_ID,
                        PRODUCT_ID,
                        ProductDocumentType.BROCHURE,
                        file
                )
        );

        verify(fileStorageService, never()).store(any(), any());
        verify(documentRepository, never()).save(any());
    }

    @Test
    void shouldNotStoreFileWhenValidationFails() {

        when(productRepository.findByIdAndInsurer_Id(
                PRODUCT_ID, INSURER_ID
        )).thenReturn(Optional.of(product));

        when(documentValidator.validateAndGetExtension(file))
                .thenThrow(new IllegalArgumentException(
                        "Only PDF, JPG and PNG files are allowed"
                ));

        assertThrows(
                IllegalArgumentException.class,
                () -> documentService.uploadDocument(
                        INSURER_ID,
                        PRODUCT_ID,
                        ProductDocumentType.BROCHURE,
                        file
                )
        );

        verify(fileStorageService, never()).store(any(), any());
        verify(documentRepository, never()).save(any());
    }

    @Test
    void shouldDeleteStoredFileWhenDatabaseSaveFails() {

        when(productRepository.findByIdAndInsurer_Id(
                PRODUCT_ID, INSURER_ID
        )).thenReturn(Optional.of(product));

        when(documentValidator.validateAndGetExtension(file))
                .thenReturn("pdf");

        when(documentValidator.getContentType("pdf"))
                .thenReturn("application/pdf");

        when(fileStorageService.store(file, "pdf"))
                .thenReturn("unique-document-reference.pdf");

        when(documentRepository.save(any(ProductDocument.class)))
                .thenThrow(new RuntimeException("Database failure"));

        assertThrows(
                RuntimeException.class,
                () -> documentService.uploadDocument(
                        INSURER_ID,
                        PRODUCT_ID,
                        ProductDocumentType.BROCHURE,
                        file
                )
        );

        verify(fileStorageService).delete(
                "unique-document-reference.pdf"
        );
    }

    @Test
    void shouldFetchProductDocuments() {

        when(productRepository.findByIdAndInsurer_Id(
                PRODUCT_ID, INSURER_ID
        )).thenReturn(Optional.of(product));

        ProductDocument document = new ProductDocument();
        document.setId(DOCUMENT_ID);
        document.setProduct(product);
        document.setDocumentType(ProductDocumentType.BROCHURE);
        document.setOriginalFileName("brochure.pdf");

        when(documentRepository
                .findByProduct_IdAndDeletedFalseOrderByUploadedAtDesc(
                        PRODUCT_ID
                )).thenReturn(List.of(document));

        ProductDocumentResponse expected =
                new ProductDocumentResponse(
                        DOCUMENT_ID,
                        PRODUCT_ID,
                        ProductDocumentType.BROCHURE,
                        "brochure.pdf",
                        "application/pdf",
                        100L,
                        null,
                        null
                );

        when(documentMapper.toResponse(document))
                .thenReturn(expected);

        List<ProductDocumentResponse> response =
                documentService.getProductDocuments(
                        INSURER_ID,
                        PRODUCT_ID
                );

        assertEquals(1, response.size());
        assertEquals(DOCUMENT_ID, response.get(0).id());
    }

    @Test
    void shouldDownloadProductDocument() {

        ProductDocument document = new ProductDocument();
        document.setId(DOCUMENT_ID);
        document.setProduct(product);
        document.setDocumentReference("document.pdf");
        document.setOriginalFileName("policy.pdf");
        document.setContentType("application/pdf");

        when(productRepository.findByIdAndInsurer_Id(
                PRODUCT_ID, INSURER_ID
        )).thenReturn(Optional.of(product));

        when(documentRepository
                .findByIdAndProduct_IdAndDeletedFalse(
                        DOCUMENT_ID,
                        PRODUCT_ID
                )).thenReturn(Optional.of(document));

        Resource resource = mock(Resource.class);

        when(fileStorageService.loadAsResource("document.pdf"))
                .thenReturn(resource);

        ProductDocumentDownload response =
                documentService.downloadDocument(
                        INSURER_ID,
                        PRODUCT_ID,
                        DOCUMENT_ID
                );

        assertNotNull(response);
        assertEquals("policy.pdf", response.originalFileName());
        assertEquals("application/pdf", response.contentType());
        assertEquals(resource, response.resource());
    }


	@Test
	void shouldSoftDeleteProductDocument() {
	
	    ProductDocument document = new ProductDocument();
	    document.setId(DOCUMENT_ID);
	    document.setProduct(product);
	    document.setDocumentReference("document.pdf");
	
	    // Required for IMS-307 audit logging
	    document.setDocumentType(ProductDocumentType.BROCHURE);
	    document.setOriginalFileName("brochure.pdf");
	
	    when(productRepository.findByIdAndInsurer_Id(
	            PRODUCT_ID, INSURER_ID
	    )).thenReturn(Optional.of(product));
	
	    when(documentRepository
	            .findByIdAndProduct_IdAndDeletedFalse(
	                    DOCUMENT_ID,
	                    PRODUCT_ID
	            )).thenReturn(Optional.of(document));
	
	    when(documentRepository.save(document))
	            .thenReturn(document);
	
	    documentService.deleteDocument(
	            INSURER_ID,
	            PRODUCT_ID,
	            DOCUMENT_ID
	    );
	
	    assertEquals(true, document.isDeleted());
	
	    verify(documentRepository).save(document);
	
	    // Verify audit logging
	    verify(productAuditService).record(
	            eq(product),
	            eq(ProductAuditAction.DOCUMENT_DELETED),
	            eq("Product document deleted"),
	            anyMap(),
	            isNull()
	    );
	
	    verify(fileStorageService).delete("document.pdf");
	}


    @Test
    void shouldThrowExceptionWhenDocumentDoesNotExist() {

        when(productRepository.findByIdAndInsurer_Id(
                PRODUCT_ID, INSURER_ID
        )).thenReturn(Optional.of(product));

        when(documentRepository
                .findByIdAndProduct_IdAndDeletedFalse(
                        DOCUMENT_ID,
                        PRODUCT_ID
                )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> documentService.getDocument(
                        INSURER_ID,
                        PRODUCT_ID,
                        DOCUMENT_ID
                )
        );
    }
}
