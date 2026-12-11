package com.ims.document.controller;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.ims.common.response.ApiResponse;
import com.ims.document.dto.PolicyDocumentDownload;
import com.ims.document.dto.PolicyDocumentResponse;
import com.ims.document.enums.PolicyDocumentType;
import com.ims.document.service.PolicyDocumentService;
import com.ims.insurer.dto.request.DocumentVerificationRequest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping(
    "/api/v1/insurers/{insurerId}/policies/{policyId}/documents"
)
public class PolicyDocumentController {

    private final PolicyDocumentService documentService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<PolicyDocumentResponse>> upload(
            @PathVariable Long insurerId,
            @PathVariable Long policyId,
            @RequestParam(required = false) Long claimId,
            @RequestParam("documentType") PolicyDocumentType documentType,
            @RequestParam("file") MultipartFile file) {

        PolicyDocumentResponse response = documentService.upload(
                insurerId, policyId, claimId, documentType, file
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success(
                        "Policy document uploaded successfully",
                        response
                )
        );
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<PolicyDocumentResponse>>> list(
            @PathVariable Long insurerId,
            @PathVariable Long policyId,
            @RequestParam(required = false) Long claimId) {

        return ResponseEntity.ok(ApiResponse.success(
                "Policy documents fetched successfully",
                documentService.getDocuments(insurerId, policyId, claimId)
        ));
    }

    @GetMapping("/{documentId}")
    public ResponseEntity<ApiResponse<PolicyDocumentResponse>> get(
            @PathVariable Long insurerId,
            @PathVariable Long policyId,
            @PathVariable Long documentId) {

        return ResponseEntity.ok(ApiResponse.success(
                "Policy document fetched successfully",
                documentService.getDocument(insurerId, policyId, documentId)
        ));
    }

    @GetMapping("/{documentId}/download")
    public ResponseEntity<Resource> download(
            @PathVariable Long insurerId,
            @PathVariable Long policyId,
            @PathVariable Long documentId) {

        PolicyDocumentDownload download = documentService.download(
                insurerId, policyId, documentId
        );

        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(
                        download.originalFileName(),
                        StandardCharsets.UTF_8
                )
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.contentType()))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        disposition.toString()
                )
                .body(download.resource());
    }

    @PatchMapping("/{documentId}/verification")
    public ResponseEntity<ApiResponse<PolicyDocumentResponse>> verify(
            @PathVariable Long insurerId,
            @PathVariable Long policyId,
            @PathVariable Long documentId,
            @Valid @RequestBody DocumentVerificationRequest request) {

        return ResponseEntity.ok(ApiResponse.success(
                "Policy document verification updated",
                documentService.verify(
                        insurerId, policyId, documentId, request
                )
        ));
    }

    @DeleteMapping("/{documentId}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable Long insurerId,
            @PathVariable Long policyId,
            @PathVariable Long documentId) {

        documentService.delete(insurerId, policyId, documentId);

        return ResponseEntity.ok(ApiResponse.success(
                "Policy document deleted successfully",
                null
        ));
    }
}