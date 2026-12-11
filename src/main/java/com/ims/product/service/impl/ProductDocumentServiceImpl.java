package com.ims.product.service.impl;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.ims.auth.security.CustomUserDetails;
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
import com.ims.product.service.ProductDocumentService;

@Service
@Transactional(readOnly = true)
public class ProductDocumentServiceImpl
        implements ProductDocumentService {

    private static final Logger log =
            LoggerFactory.getLogger(ProductDocumentServiceImpl.class);

    private final ProductRepository productRepository;
    private final ProductDocumentRepository documentRepository;
    private final ProductDocumentMapper documentMapper;
    private final InsurerDocumentValidator documentValidator;
    private final FileStorageService fileStorageService;
    private final ProductAuditService productAuditService;

    public ProductDocumentServiceImpl(
            ProductRepository productRepository,
            ProductDocumentRepository documentRepository,
            ProductDocumentMapper documentMapper,
            InsurerDocumentValidator documentValidator,
            FileStorageService fileStorageService,
            ProductAuditService productAuditService) {

        this.productRepository = productRepository;
        this.documentRepository = documentRepository;
        this.documentMapper = documentMapper;
        this.documentValidator = documentValidator;
        this.fileStorageService = fileStorageService;
        this.productAuditService = productAuditService;
    }

    // IMS-305: Upload product document

    @Override
    @Transactional
    public ProductDocumentResponse uploadDocument(
            Long insurerId,
            Long productId,
            ProductDocumentType documentType,
            MultipartFile file) {

        InsuranceProduct product =
                findProduct(insurerId, productId);

        if (documentType == null) {
            throw new IllegalArgumentException(
                    "Document type is required"
            );
        }

        // Reuse existing IMS-205 validation
        String extension =
                documentValidator.validateAndGetExtension(file);

        String contentType =
                documentValidator.getContentType(extension);

        // Store physical file
        String documentReference =
                fileStorageService.store(file, extension);

        try {

            ProductDocument document = new ProductDocument();

            document.setProduct(product);
            document.setDocumentType(documentType);
            document.setDocumentReference(documentReference);
            document.setOriginalFileName(
                    getSafeOriginalFileName(file)
            );
            document.setContentType(contentType);
            document.setFileSize(file.getSize());
            document.setUploadedBy(getCurrentUserId());
            document.setDeleted(false);

            ProductDocument savedDocument =
                    documentRepository.save(document);

            // IMS-307: Audit product document upload
            productAuditService.record(
                    product,
                    ProductAuditAction.DOCUMENT_UPLOADED,
                    "Product document uploaded",
                    null,
                    Map.of(
                            "documentType",
                            savedDocument.getDocumentType().name(),
                            "originalFileName",
                            savedDocument.getOriginalFileName()
                    )
            );

            return documentMapper.toResponse(savedDocument);

        } catch (RuntimeException exception) {

            // DB save failed: remove already stored physical file
            try {
                fileStorageService.delete(documentReference);
            } catch (RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
            }

            throw exception;
        }
    }

    // IMS-305: Get all documents of a product

    @Override
    public List<ProductDocumentResponse> getProductDocuments(
            Long insurerId,
            Long productId) {

        findProduct(insurerId, productId);

        return documentRepository
                .findByProduct_IdAndDeletedFalseOrderByUploadedAtDesc(
                        productId
                )
                .stream()
                .map(documentMapper::toResponse)
                .toList();
    }

    // IMS-305: Get document metadata

    @Override
    public ProductDocumentResponse getDocument(
            Long insurerId,
            Long productId,
            Long documentId) {

        findProduct(insurerId, productId);

        ProductDocument document =
                findDocument(productId, documentId);

        return documentMapper.toResponse(document);
    }

    // IMS-305: Download product document

    @Override
    public ProductDocumentDownload downloadDocument(
            Long insurerId,
            Long productId,
            Long documentId) {

        findProduct(insurerId, productId);

        ProductDocument document =
                findDocument(productId, documentId);

        Resource resource =
                fileStorageService.loadAsResource(
                        document.getDocumentReference()
                );

        return new ProductDocumentDownload(
                resource,
                document.getOriginalFileName(),
                document.getContentType()
        );
    }

    // IMS-305: Soft delete product document

    @Override
    @Transactional
    public void deleteDocument(
            Long insurerId,
            Long productId,
            Long documentId) {

        findProduct(insurerId, productId);

        ProductDocument document =
                findDocument(productId, documentId);

        document.setDeleted(true);
        documentRepository.save(document);
        
     // IMS-307: Audit product document deletion
        productAuditService.record(
                document.getProduct(),
                ProductAuditAction.DOCUMENT_DELETED,
                "Product document deleted",
                Map.of(
                        "documentType",
                        document.getDocumentType().name(),
                        "originalFileName",
                        document.getOriginalFileName()
                ),
                null
        );

        String documentReference =
                document.getDocumentReference();

        // Physical deletion happens only after DB transaction commits
        if (TransactionSynchronizationManager
                .isSynchronizationActive()) {

            TransactionSynchronizationManager
                    .registerSynchronization(
                            new TransactionSynchronization() {

                @Override
                public void afterCommit() {

                    try {
                        fileStorageService.delete(documentReference);
                    } catch (RuntimeException exception) {

                        log.error(
                                "Unable to delete physical product document. "
                                + "Document ID: {}",
                                documentId,
                                exception
                        );
                    }
                }
            });

        } else {
            fileStorageService.delete(documentReference);
        }
    }

    // Find product under the requested insurer
    private InsuranceProduct findProduct(
            Long insurerId,
            Long productId) {

        return productRepository
                .findByIdAndInsurer_Id(productId, insurerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with ID: " + productId
                        )
                );
    }

    // Find active document under the requested product
    private ProductDocument findDocument(
            Long productId,
            Long documentId) {

        return documentRepository
                .findByIdAndProduct_IdAndDeletedFalse(
                        documentId,
                        productId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product document not found with ID: "
                                + documentId
                        )
                );
    }

    // Avoid storing any client-supplied directory path
    private String getSafeOriginalFileName(MultipartFile file) {

        String originalName = file.getOriginalFilename();

        if (originalName == null || originalName.isBlank()) {
            return "document";
        }

        String safeName = originalName.replace("\\", "/");

        safeName = safeName.substring(
                safeName.lastIndexOf('/') + 1
        );

        safeName = safeName.replaceAll(
                "[\\p{Cntrl}]",
                "_"
        );

        if (safeName.length() > 255) {
            throw new IllegalArgumentException(
                    "File name cannot exceed 255 characters"
            );
        }

        return safeName;
    }

    // Get current logged-in application user ID
    private Long getCurrentUserId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null
                && authentication.getPrincipal()
                        instanceof CustomUserDetails userDetails) {

            return userDetails.getId();
        }

        return null;
    }
}
