
package com.ims.insurer.controller;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.core.io.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.ims.common.response.ApiResponse;
import com.ims.insurer.dto.response.InsurerDocumentDownload;
import com.ims.insurer.dto.response.InsurerDocumentResponse;
import com.ims.insurer.enums.InsurerDocumentType;
import com.ims.insurer.service.InsurerDocumentService;

@RestController
@RequestMapping("/api/v1/insurers/{insurerId}/documents")
public class InsurerDocumentController {

    private final InsurerDocumentService documentService;

    public InsurerDocumentController(
            InsurerDocumentService documentService) {

        this.documentService = documentService;
    }

    // Upload document
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<InsurerDocumentResponse>>
            uploadDocument(

            @PathVariable Long insurerId,

            @RequestParam("documentType")
            InsurerDocumentType documentType,

            @RequestParam("file")
            MultipartFile file) {

        InsurerDocumentResponse response =
                documentService.uploadDocument(
                        insurerId,
                        documentType,
                        file
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Insurer document uploaded successfully",
                        response
                ));
    }

    // Get all documents of an insurer
    @GetMapping
    public ResponseEntity<ApiResponse<List<InsurerDocumentResponse>>>
            getInsurerDocuments(
                    @PathVariable Long insurerId) {

        List<InsurerDocumentResponse> documents =
                documentService.getInsurerDocuments(insurerId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Insurer documents fetched successfully",
                        documents
                )
        );
    }

    // Download a specific document
    @GetMapping("/{documentId}/download")
    public ResponseEntity<Resource> downloadDocument(

            @PathVariable Long insurerId,
            @PathVariable Long documentId) {

        InsurerDocumentDownload download =
                documentService.downloadDocument(
                        insurerId,
                        documentId
                );

        ContentDisposition contentDisposition =
                ContentDisposition.attachment()
                        .filename(
                                download.originalFileName(),
                                StandardCharsets.UTF_8
                        )
                        .build();

        return ResponseEntity.ok()
                .contentType(
                        MediaType.parseMediaType(download.contentType())
                )
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        contentDisposition.toString()
                )
                .body(download.resource());
    }
    
    
}
