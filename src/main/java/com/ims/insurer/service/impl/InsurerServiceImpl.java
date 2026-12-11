
package com.ims.insurer.service.impl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.ims.common.exception.DuplicateResourceException;
import com.ims.common.exception.ResourceNotFoundException;
import com.ims.insurer.dto.request.InsurerRequest;
import com.ims.insurer.dto.request.InsurerUpdateRequest;
import com.ims.insurer.dto.response.InsurerPageResponse;
import com.ims.insurer.dto.response.InsurerResponse;
import com.ims.insurer.entity.Insurer;
import com.ims.insurer.enums.InsurerStatus;
import com.ims.insurer.mapper.InsurerMapper;
import com.ims.insurer.repository.InsurerRepository;
import com.ims.insurer.service.InsurerAuditService;
import com.ims.insurer.service.InsurerService;
import com.ims.insurer.specification.InsurerSpecification;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InsurerServiceImpl implements InsurerService {

    private final InsurerRepository insurerRepository;
    private final InsurerMapper insurerMapper;
    private final InsurerAuditService auditService;
    private final ObjectMapper objectMapper;

    // IMS-201: Insurer Registration

    @Override
    @Transactional
    public InsurerResponse registerInsurer(InsurerRequest request) {

        String registrationNumber =
                request.registrationNumber().trim();

        if (insurerRepository.existsByRegistrationNumber(registrationNumber)) {
            throw new DuplicateResourceException(
                "Insurer registration number already exists"
            );
        }

        Insurer insurer = insurerMapper.toEntity(request);

        insurer.setRegistrationNumber(registrationNumber);
        insurer.setInsurerCode(generateInsurerCode());
        insurer.setStatus(InsurerStatus.PENDING_VERIFICATION);

        Insurer savedInsurer = insurerRepository.save(insurer);

        // Capture initial insurer details
        Map<String, Object> newValue = new LinkedHashMap<>();

        newValue.put("companyName", savedInsurer.getCompanyName());
        newValue.put("registrationNumber", savedInsurer.getRegistrationNumber());
        newValue.put("status", savedInsurer.getStatus().name());

        // Save audit record
        auditService.recordAudit(
            savedInsurer.getId(),
            "CREATED",
            "New insurer registered",
            null,
            toJson(newValue),
            null
        );

        return insurerMapper.toResponse(savedInsurer);
    }

    // Get Insurer By ID

    @Override
    public InsurerResponse getInsurerById(Long id) {

        Insurer insurer = insurerRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Insurer not found with ID: " + id
            ));

        return insurerMapper.toResponse(insurer);
    }

    // Get All Insurers With Pagination

    @Override
    public InsurerPageResponse getAllInsurers(
            int page,
            int size,
            String sortBy,
            String direction) {

        if (page < 0) {
            throw new IllegalArgumentException(
                "Page number cannot be negative"
            );
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                "Page size must be between 1 and 100"
            );
        }

        if (!"id".equals(sortBy)
                && !"companyName".equals(sortBy)
                && !"createdAt".equals(sortBy)
                && !"status".equals(sortBy)) {

            throw new IllegalArgumentException(
                "Invalid sort field"
            );
        }

        Sort.Direction sortDirection;

        try {
            sortDirection = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new IllegalArgumentException(
                "Direction must be asc or desc"
            );
        }

        Pageable pageable = PageRequest.of(
            page,
            size,
            Sort.by(sortDirection, sortBy)
        );

        Page<Insurer> insurerPage =
            insurerRepository.findAll(pageable);

        return new InsurerPageResponse(
            insurerPage.getContent()
                .stream()
                .map(insurerMapper::toResponse)
                .toList(),
            insurerPage.getNumber(),
            insurerPage.getSize(),
            insurerPage.getTotalElements(),
            insurerPage.getTotalPages(),
            insurerPage.isLast()
        );
    }

    // Search Insurers

    @Override
    public InsurerPageResponse searchInsurers(
            String keyword,
            String companyName,
            String insurerCode,
            String registrationNumber,
            String status,
            int page,
            int size,
            String sortBy,
            String direction) {

        if (status != null && !status.trim().isEmpty()) {
            try {
                InsurerStatus.valueOf(
                    status.trim().toUpperCase(Locale.ROOT)
                );
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException(
                    "Invalid insurer status: " + status
                );
            }
        }

        validatePagination(page, size);

        validateSortField(sortBy);

        Specification<Insurer> specification =
            InsurerSpecification.buildSearchSpecification(
                keyword,
                companyName,
                insurerCode,
                registrationNumber,
                status
            );

        Sort.Direction sortDirection;

        try {
            sortDirection = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new IllegalArgumentException(
                "Direction must be asc or desc"
            );
        }

        Pageable pageable = PageRequest.of(
            page,
            size,
            Sort.by(sortDirection, sortBy)
        );

        Page<Insurer> insurerPage =
            insurerRepository.findAll(specification, pageable);

        return new InsurerPageResponse(
            insurerPage.getContent()
                .stream()
                .map(insurerMapper::toResponse)
                .toList(),
            insurerPage.getNumber(),
            insurerPage.getSize(),
            insurerPage.getTotalElements(),
            insurerPage.getTotalPages(),
            insurerPage.isLast()
        );
    }

    // IMS-204: Insurer Profile Update

    @Override
    @Transactional
    public InsurerResponse updateInsurer(
            Long id,
            InsurerUpdateRequest request) {

        // Step 1: Find existing insurer
        Insurer insurer = insurerRepository.findById(id)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "Insurer not found with id: " + id
                )
            );

        // Step 2: Check duplicate registration number
        boolean registrationNumberExists =
            insurerRepository.existsByRegistrationNumberAndIdNot(
                request.registrationNumber(),
                id
            );

        if (registrationNumberExists) {
            throw new DuplicateResourceException(
                "Registration number already exists: "
                    + request.registrationNumber()
            );
        }

        // Step 3: Capture old values before update
        Map<String, Object> oldValue = new LinkedHashMap<>();

        oldValue.put("companyName", insurer.getCompanyName());
        oldValue.put("registrationNumber", insurer.getRegistrationNumber());
        oldValue.put("contactEmail", insurer.getContactEmail());
        oldValue.put("contactPhone", insurer.getContactPhone());
        oldValue.put("address", insurer.getAddress());

        // Step 4: Update allowed fields
        insurer.setCompanyName(request.companyName());
        insurer.setRegistrationNumber(request.registrationNumber());
        insurer.setContactEmail(request.contactEmail());
        insurer.setContactPhone(request.contactPhone());
        insurer.setAddress(request.address());

        // Step 5: Save updated insurer
        Insurer updatedInsurer = insurerRepository.save(insurer);

        // Step 6: Capture new values
        Map<String, Object> newValue = new LinkedHashMap<>();

        newValue.put("companyName", updatedInsurer.getCompanyName());
        newValue.put("registrationNumber", updatedInsurer.getRegistrationNumber());
        newValue.put("contactEmail", updatedInsurer.getContactEmail());
        newValue.put("contactPhone", updatedInsurer.getContactPhone());
        newValue.put("address", updatedInsurer.getAddress());

        // Step 7: Save audit history
        auditService.recordAudit(
            updatedInsurer.getId(),
            "UPDATED",
            "Insurer profile updated",
            toJson(oldValue),
            toJson(newValue),
            null
        );

        // Step 8: Return response
        return insurerMapper.toResponse(updatedInsurer);
    }

    // Pagination Validation

    private void validatePagination(int page, int size) {

        if (page < 0) {
            throw new IllegalArgumentException(
                "Page number cannot be negative"
            );
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                "Page size must be between 1 and 100"
            );
        }
    }

    // Sorting Validation

    private void validateSortField(String sortBy) {

        if (sortBy == null || !List.of(
                "id",
                "companyName",
                "insurerCode",
                "registrationNumber",
                "createdAt",
                "status"
            ).contains(sortBy)) {

            throw new IllegalArgumentException(
                "Invalid sort field"
            );
        }
    }

    // Generate Insurer Code

    private String generateInsurerCode() {

        return "INS-" +
            UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase(Locale.ROOT);
    }

    // Convert Map To JSON

    private String toJson(Map<String, Object> value) {

        try {
            return objectMapper.writeValueAsString(value);

        } catch (JsonProcessingException ex) {

            throw new IllegalStateException(
                "Failed to serialize insurer audit data",
                ex
            );
        }
    }
    
    
}
