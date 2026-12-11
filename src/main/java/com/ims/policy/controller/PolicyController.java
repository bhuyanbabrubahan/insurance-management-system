package com.ims.policy.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.ims.common.response.ApiResponse;
import com.ims.policy.dto.PolicyCreateRequest;
import com.ims.policy.dto.PolicyResponse;
import com.ims.policy.service.PolicyService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/policies")
@RequiredArgsConstructor
public class PolicyController {

    private final PolicyService policyService;

    @PostMapping
    public ResponseEntity<ApiResponse<PolicyResponse>> create(
            @Valid @RequestBody PolicyCreateRequest request) {

        PolicyResponse response = policyService.create(request);

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(
                ApiResponse.success(
                    "Policy created and awaiting payment",
                    response
                )
            );
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PolicyResponse>> getById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Policy details fetched successfully",
                policyService.getById(id)
            )
        );
    }
}