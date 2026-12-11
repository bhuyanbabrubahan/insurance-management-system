
package com.ims.customer.service.impl;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.security.access.AccessDeniedException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ims.common.exception.DuplicateResourceException;
import com.ims.common.exception.ResourceNotFoundException;
import com.ims.common.security.ResourceOwnershipGuard;

import com.ims.customer.dto.request.CustomerCreateRequest;
import com.ims.customer.dto.request.CustomerUpdateRequest;
import com.ims.customer.dto.request.CustomerStatusRequest;
import com.ims.customer.dto.request.KycDecisionRequest;

import com.ims.customer.dto.response.CustomerPageResponse;
import com.ims.customer.dto.response.CustomerResponse;

import com.ims.customer.entity.Customer;

import com.ims.customer.enums.CustomerStatus;
import com.ims.customer.enums.KycStatus;

import com.ims.customer.mapper.CustomerMapper;
import com.ims.customer.repository.CustomerRepository;
import com.ims.customer.service.CustomerService;
import com.ims.customer.specification.CustomerSpecification;

import com.ims.insurer.repository.InsurerRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerServiceImpl implements CustomerService {

    private static final Set<String> SORT_FIELDS = Set.of(
        "id",
        "customerCode",
        "fullName",
        "email",
        "phone",
        "kycStatus",
        "status",
        "createdAt",
        "updatedAt"
    );

    private final CustomerRepository customerRepository;

    private final InsurerRepository insurerRepository;

    private final CustomerMapper customerMapper;

    private final ResourceOwnershipGuard ownershipGuard;

    // -------------------------------------------------
    // CUSTOMER REGISTRATION
    // -------------------------------------------------

    @Override
    @Transactional
    public CustomerResponse create(CustomerCreateRequest request) {

        Long insurerId = resolveInsurerIdForCreate(
            request.insurerId()
        );

        if (!insurerRepository.existsById(insurerId)) {
            throw new ResourceNotFoundException(
                "Insurer not found with ID: " + insurerId
            );
        }

        String email = request.email()
            .trim()
            .toLowerCase(Locale.ROOT);

        if (customerRepository
                .existsByInsurerIdAndEmailIgnoreCase(
                    insurerId,
                    email
                )) {

            throw new DuplicateResourceException(
                "A customer with this email already exists for this insurer"
            );
        }

        Customer customer = customerMapper.toEntity(request);

        customer.setInsurerId(insurerId);

        customer.setCustomerCode(generateCustomerCode());

        customer.setKycStatus(KycStatus.NOT_SUBMITTED);

        customer.setStatus(CustomerStatus.ACTIVE);

        Customer savedCustomer = customerRepository.save(customer);

        return customerMapper.toResponse(savedCustomer);
    }

    // -------------------------------------------------
    // GET CUSTOMER BY ID
    // -------------------------------------------------

    @Override
    public CustomerResponse getById(Long id) {

        Customer customer = findAccessibleCustomer(id);

        return customerMapper.toResponse(customer);
    }

    // -------------------------------------------------
    // UPDATE CUSTOMER PROFILE
    // -------------------------------------------------

    @Override
    @Transactional
    public CustomerResponse update(
            Long id,
            CustomerUpdateRequest request) {

        Customer customer = findAccessibleCustomer(id);

        String email = request.email()
            .trim()
            .toLowerCase(Locale.ROOT);

        boolean duplicateEmail =
            customerRepository
                .existsByInsurerIdAndEmailIgnoreCaseAndIdNot(
                    customer.getInsurerId(),
                    email,
                    id
                );

        if (duplicateEmail) {
            throw new DuplicateResourceException(
                "A customer with this email already exists for this insurer"
            );
        }

        customerMapper.update(customer, request);

        Customer updatedCustomer = customerRepository.save(customer);

        return customerMapper.toResponse(updatedCustomer);
    }

    // -------------------------------------------------
    // UPDATE KYC STATUS
    // -------------------------------------------------

    @Override
    @Transactional
    public CustomerResponse updateKyc(
            Long id,
            KycDecisionRequest request) {

        Customer customer = findAccessibleCustomer(id);

        if (request.status() == KycStatus.NOT_SUBMITTED) {

            throw new IllegalArgumentException(
                "KYC status cannot be changed back to NOT_SUBMITTED"
            );
        }

        if (request.status() == KycStatus.REJECTED
                && (request.remarks() == null
                    || request.remarks().isBlank())) {

            throw new IllegalArgumentException(
                "Remarks are required when KYC is rejected"
            );
        }

        customer.setKycStatus(request.status());

        customer.setKycRemarks(
            request.remarks() == null || request.remarks().isBlank()
                ? null
                : request.remarks().trim()
        );

        Customer updatedCustomer = customerRepository.save(customer);

        return customerMapper.toResponse(updatedCustomer);
    }

    // -------------------------------------------------
    // UPDATE CUSTOMER ACTIVE / INACTIVE STATUS
    // -------------------------------------------------

    @Override
    @Transactional
    public CustomerResponse updateStatus(
            Long id,
            CustomerStatusRequest request) {

        Customer customer = findAccessibleCustomer(id);

        customer.setStatus(request.status());

        Customer updatedCustomer = customerRepository.save(customer);

        return customerMapper.toResponse(updatedCustomer);
    }

    // -------------------------------------------------
    // SEARCH + FILTER + PAGINATION
    // -------------------------------------------------

    @Override
    public CustomerPageResponse search(
            Long requestedInsurerId,
            String keyword,
            String kycStatus,
            String status,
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

        if (sortBy == null || !SORT_FIELDS.contains(sortBy)) {
            throw new IllegalArgumentException(
                "Unsupported sort field: " + sortBy
            );
        }

        Long insurerId = resolveInsurerIdForSearch(
            requestedInsurerId
        );

        Sort.Direction sortDirection;

        try {

            sortDirection = Sort.Direction.fromString(direction);

        } catch (IllegalArgumentException ex) {

            throw new IllegalArgumentException(
                "Sort direction must be 'asc' or 'desc'"
            );
        }

        Pageable pageable = PageRequest.of(
            page,
            size,
            Sort.by(sortDirection, sortBy)
        );

        Page<Customer> customerPage =
            customerRepository.findAll(
                CustomerSpecification.search(
                    insurerId,
                    keyword,
                    kycStatus,
                    status
                ),
                pageable
            );

        return new CustomerPageResponse(

            customerPage.getContent()
                .stream()
                .map(customerMapper::toResponse)
                .toList(),

            customerPage.getNumber(),

            customerPage.getSize(),

            customerPage.getTotalElements(),

            customerPage.getTotalPages(),

            customerPage.isLast()
        );
    }

    // -------------------------------------------------
    // FIND CUSTOMER WITH OWNERSHIP CHECK
    // -------------------------------------------------

    private Customer findAccessibleCustomer(Long id) {

        if (ownershipGuard.isSuperAdmin()) {

            return customerRepository.findById(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Customer not found with ID: " + id
                    )
                );
        }

        Long insurerId = ownershipGuard.currentInsurerId();

        return customerRepository
            .findByIdAndInsurerId(id, insurerId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "Customer not found with ID: " + id
                )
            );
    }

    // -------------------------------------------------
    // RESOLVE INSURER FOR CUSTOMER CREATION
    // -------------------------------------------------

    private Long resolveInsurerIdForCreate(Long requestedInsurerId) {

        if (ownershipGuard.isSuperAdmin()) {

            if (requestedInsurerId == null) {
                throw new IllegalArgumentException(
                    "insurerId is required for Super Admin"
                );
            }

            return requestedInsurerId;
        }

        Long ownInsurerId = ownershipGuard.currentInsurerId();

        if (requestedInsurerId != null
                && !ownInsurerId.equals(requestedInsurerId)) {

            throw new AccessDeniedException(
                "You are not authorized to manage customers of this insurer"
            );
        }

        return ownInsurerId;
    }

    // -------------------------------------------------
    // RESOLVE INSURER FOR SEARCH
    // -------------------------------------------------

    private Long resolveInsurerIdForSearch(Long requestedInsurerId) {

        if (ownershipGuard.isSuperAdmin()) {

            // Super Admin can search across all insurers
            // when insurerId is not supplied.
            return requestedInsurerId;
        }

        Long ownInsurerId = ownershipGuard.currentInsurerId();

        if (requestedInsurerId != null
                && !ownInsurerId.equals(requestedInsurerId)) {

            throw new AccessDeniedException(
                "You are not authorized to view customers of this insurer"
            );
        }

        // Ignore caller's attempt to change insurer scope.
        return ownInsurerId;
    }

    // -------------------------------------------------
    // CUSTOMER CODE GENERATION
    // -------------------------------------------------

    private String generateCustomerCode() {

        return "CUS-"
            + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase(Locale.ROOT);
    }
}
