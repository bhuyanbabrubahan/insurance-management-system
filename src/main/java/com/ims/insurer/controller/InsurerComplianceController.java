package com.ims.insurer.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ims.common.response.ApiResponse;
import com.ims.insurer.dto.request.DocumentVerificationRequest;
import com.ims.insurer.dto.response.InsurerDocumentResponse;
import com.ims.insurer.service.InsurerDocumentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
public class InsurerComplianceController {

    private final InsurerDocumentService documentService;

    public InsurerComplianceController(
            InsurerDocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping("/insurer-documents/pending")
    public ResponseEntity<ApiResponse<List<InsurerDocumentResponse>>>
            getPendingDocuments() {

        List<InsurerDocumentResponse> documents =
                documentService.getPendingDocuments();

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Pending documents fetched successfully",
                        documents
                )
        );
    }

    @PutMapping(
        "/insurers/{insurerId}/documents/{documentId}/verification"
    )
    public ResponseEntity<ApiResponse<InsurerDocumentResponse>>
            verifyDocument(
                @PathVariable Long insurerId,
                @PathVariable Long documentId,
                @Valid @RequestBody DocumentVerificationRequest request) {

        InsurerDocumentResponse response =
                documentService.verifyDocument(
                        insurerId,
                        documentId,
                        request
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Document verification completed successfully",
                        response
                )
        );
    }
}
