package com.ims.insurer.controller;

import com.ims.common.response.ApiResponse;
import com.ims.insurer.dto.request.InsurerStatusChangeRequest;
import com.ims.insurer.dto.response.InsurerLifecycleResponse;
import com.ims.insurer.service.InsurerLifecycleService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/insurers")
public class InsurerLifecycleController {

    private final InsurerLifecycleService lifecycleService;

    public InsurerLifecycleController(
            InsurerLifecycleService lifecycleService) {
        this.lifecycleService = lifecycleService;
    }

    @PostMapping("/{insurerId}/activation")
    public ResponseEntity<ApiResponse<InsurerLifecycleResponse>> activate(
            @PathVariable Long insurerId) {

        InsurerLifecycleResponse response =
            lifecycleService.activateInsurer(insurerId);

        return ResponseEntity.ok(
            ApiResponse.success(
                "Insurer activated successfully",
                response
            )
        );
    }

    @PostMapping("/{insurerId}/suspension")
    public ResponseEntity<ApiResponse<InsurerLifecycleResponse>> suspend(
            @PathVariable Long insurerId,
            @Valid @RequestBody InsurerStatusChangeRequest request) {

        InsurerLifecycleResponse response =
            lifecycleService.suspendInsurer(insurerId, request);

        return ResponseEntity.ok(
            ApiResponse.success(
                "Insurer suspended successfully",
                response
            )
        );
    }

    @PostMapping("/{insurerId}/reactivation")
    public ResponseEntity<ApiResponse<InsurerLifecycleResponse>> reactivate(
            @PathVariable Long insurerId,
            @Valid @RequestBody InsurerStatusChangeRequest request) {

        InsurerLifecycleResponse response =
            lifecycleService.reactivateInsurer(insurerId, request);

        return ResponseEntity.ok(
            ApiResponse.success(
                "Insurer reactivated successfully",
                response
            )
        );
    }
}
