
package com.ims.product.controller;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.ims.common.response.ApiResponse;
import com.ims.product.dto.response.ProductDocumentDownload;
import com.ims.product.dto.response.ProductDocumentResponse;
import com.ims.product.enums.ProductDocumentType;
import com.ims.product.service.ProductDocumentService;

@RestController
@RequestMapping(
    "/api/v1/insurers/{insurerId}/products/{productId}/documents"
)
public class ProductDocumentController {

    private final ProductDocumentService documentService;

    public ProductDocumentController(
            ProductDocumentService documentService) {

        this.documentService = documentService;
    }

    // Upload product document

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ProductDocumentResponse>>
            uploadDocument(

            @PathVariable Long insurerId,
            @PathVariable Long productId,

            @RequestParam("documentType")
            ProductDocumentType documentType,

            @RequestParam("file")
            MultipartFile file) {

        ProductDocumentResponse response =
                documentService.uploadDocument(
                        insurerId,
                        productId,
                        documentType,
                        file
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Product document uploaded successfully",
                        response
                ));
    }

    // List product documents

    @GetMapping
    public ResponseEntity<ApiResponse<List<ProductDocumentResponse>>>
            getProductDocuments(

            @PathVariable Long insurerId,
            @PathVariable Long productId) {

        List<ProductDocumentResponse> response =
                documentService.getProductDocuments(
                        insurerId,
                        productId
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Product documents fetched successfully",
                        response
                )
        );
    }

    // Get document metadata

    @GetMapping("/{documentId}")
    public ResponseEntity<ApiResponse<ProductDocumentResponse>>
            getDocument(

            @PathVariable Long insurerId,
            @PathVariable Long productId,
            @PathVariable Long documentId) {

        ProductDocumentResponse response =
                documentService.getDocument(
                        insurerId,
                        productId,
                        documentId
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Product document fetched successfully",
                        response
                )
        );
    }

    // Download document

    @GetMapping("/{documentId}/download")
    public ResponseEntity<Resource> downloadDocument(

            @PathVariable Long insurerId,
            @PathVariable Long productId,
            @PathVariable Long documentId) {

        ProductDocumentDownload download =
                documentService.downloadDocument(
                        insurerId,
                        productId,
                        documentId
                );

        ContentDisposition disposition =
                ContentDisposition.attachment()
                        .filename(
                                download.originalFileName(),
                                StandardCharsets.UTF_8
                        )
                        .build();

        return ResponseEntity.ok()
                .contentType(
                        MediaType.parseMediaType(
                                download.contentType()
                        )
                )
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        disposition.toString()
                )
                .body(download.resource());
    }

    // Delete document

    @DeleteMapping("/{documentId}")
    public ResponseEntity<ApiResponse<Void>>
            deleteDocument(

            @PathVariable Long insurerId,
            @PathVariable Long productId,
            @PathVariable Long documentId) {

        documentService.deleteDocument(
                insurerId,
                productId,
                documentId
        );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Product document deleted successfully",
                        null
                )
        );
    }
}
