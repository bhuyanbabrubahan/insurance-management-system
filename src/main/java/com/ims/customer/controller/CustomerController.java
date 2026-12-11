
package com.ims.customer.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ims.common.response.ApiResponse;

import com.ims.customer.dto.request.CustomerCreateRequest;
import com.ims.customer.dto.request.CustomerUpdateRequest;
import com.ims.customer.dto.request.CustomerStatusRequest;
import com.ims.customer.dto.request.KycDecisionRequest;

import com.ims.customer.dto.response.CustomerPageResponse;
import com.ims.customer.dto.response.CustomerResponse;

import com.ims.customer.service.CustomerService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    // REGISTER CUSTOMER
    @PostMapping
    public ResponseEntity<ApiResponse<CustomerResponse>> create(
            @Valid @RequestBody CustomerCreateRequest request) {

        CustomerResponse response = customerService.create(request);

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(
                ApiResponse.success(
                    "Customer registered successfully",
                    response
                )
            );
    }

    // GET CUSTOMER BY ID
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerResponse>> getById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Customer details fetched successfully",
                customerService.getById(id)
            )
        );
    }

    // UPDATE CUSTOMER PROFILE
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody CustomerUpdateRequest request) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Customer profile updated successfully",
                customerService.update(id, request)
            )
        );
    }

    // UPDATE KYC
    @PatchMapping("/{id}/kyc")
    public ResponseEntity<ApiResponse<CustomerResponse>> updateKyc(
            @PathVariable Long id,
            @Valid @RequestBody KycDecisionRequest request) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Customer KYC status updated successfully",
                customerService.updateKyc(id, request)
            )
        );
    }

    // UPDATE CUSTOMER ACTIVE / INACTIVE STATUS
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<CustomerResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody CustomerStatusRequest request) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Customer status updated successfully",
                customerService.updateStatus(id, request)
            )
        );
    }

    // SEARCH + FILTER + PAGINATION
    @GetMapping
    public ResponseEntity<ApiResponse<CustomerPageResponse>> search(

            @RequestParam(required = false)
            Long insurerId,

            @RequestParam(required = false)
            String keyword,

            @RequestParam(required = false)
            String kycStatus,

            @RequestParam(required = false)
            String status,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "10")
            int size,

            @RequestParam(defaultValue = "createdAt")
            String sortBy,

            @RequestParam(defaultValue = "desc")
            String direction) {

        CustomerPageResponse response = customerService.search(
            insurerId,
            keyword,
            kycStatus,
            status,
            page,
            size,
            sortBy,
            direction
        );

        return ResponseEntity.ok(
            ApiResponse.success(
                "Customers fetched successfully",
                response
            )
        );
    }
}
