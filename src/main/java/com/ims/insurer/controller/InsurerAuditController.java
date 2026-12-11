package com.ims.insurer.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.ims.common.response.ApiResponse;
import com.ims.insurer.dto.response.InsurerAuditPageResponse;
import com.ims.insurer.service.InsurerAuditService;

@RestController
@RequestMapping("/api/v1/insurers")
public class InsurerAuditController {

    private final InsurerAuditService auditService;

    public InsurerAuditController(
            InsurerAuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping("/{insurerId}/audit-history")
    public ResponseEntity<ApiResponse<InsurerAuditPageResponse>>
            getAuditHistory(

            @PathVariable Long insurerId,

            @RequestParam(required = false)
            String action,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "10")
            int size) {

        InsurerAuditPageResponse response =
            auditService.getAuditHistory(
                insurerId,
                action,
                page,
                size
            );

        return ResponseEntity.ok(
            ApiResponse.success(
                "Insurer audit history retrieved successfully",
                response
            )
        );
    }
}
