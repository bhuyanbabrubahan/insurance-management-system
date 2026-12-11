
package com.ims.insurer.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ims.common.response.ApiResponse;
import com.ims.insurer.dto.request.InsurerRequest;
import com.ims.insurer.dto.request.InsurerUpdateRequest;
import com.ims.insurer.dto.response.InsurerPageResponse;
import com.ims.insurer.dto.response.InsurerResponse;
import com.ims.insurer.service.InsurerService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/insurers")
@RequiredArgsConstructor
public class InsurerController {

    private final InsurerService insurerService;

    @PostMapping
    public ResponseEntity<ApiResponse<InsurerResponse>> registerInsurer(
            @Valid @RequestBody InsurerRequest request) {

        InsurerResponse response =
                insurerService.registerInsurer(request);

        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success(
                "Insurer registered successfully",
                response
            ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<InsurerResponse>> getInsurerById(
            @PathVariable Long id) {

        InsurerResponse response =
                insurerService.getInsurerById(id);

        return ResponseEntity.ok(
            ApiResponse.success(
                "Insurer details fetched successfully",
                response
            )
        );
    }
    
    @GetMapping
    public ResponseEntity<ApiResponse<InsurerPageResponse>> getAllInsurers(

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size,

            @RequestParam(defaultValue = "id") String sortBy,

            @RequestParam(defaultValue = "asc") String direction) {

        InsurerPageResponse response =
            insurerService.getAllInsurers(
                page,
                size,
                sortBy,
                direction
            );

        return ResponseEntity.ok(
            ApiResponse.success(
                "Insurer list fetched successfully",
                response
            )
        );
    }
    

	@GetMapping("/search")
	public ResponseEntity<ApiResponse<InsurerPageResponse>> searchInsurers(
	
	        @RequestParam(required = false) String keyword,
	
	        @RequestParam(required = false) String companyName,
	
	        @RequestParam(required = false) String insurerCode,
	
	        @RequestParam(required = false) String registrationNumber,
	
	        @RequestParam(required = false) String status,
	
	        @RequestParam(defaultValue = "0") int page,
	
	        @RequestParam(defaultValue = "10") int size,
	
	        @RequestParam(defaultValue = "id") String sortBy,
	
	        @RequestParam(defaultValue = "asc") String direction) {
	
	    InsurerPageResponse response =
	        insurerService.searchInsurers(
	            keyword,
	            companyName,
	            insurerCode,
	            registrationNumber,
	            status,
	            page,
	            size,
	            sortBy,
	            direction
	        );
	
	    return ResponseEntity.ok(
	        ApiResponse.success(
	            "Insurers searched successfully",
	            response
	        )
	    );
	}


	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<InsurerResponse>> updateInsurer(
	        @PathVariable Long id,
	        @Valid @RequestBody InsurerUpdateRequest request) {
	
	    InsurerResponse response = insurerService.updateInsurer(id, request);
	
	    return ResponseEntity.ok(
	            ApiResponse.success("Insurer profile updated successfully", response)
	    );
	}

}
