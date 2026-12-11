
package com.ims.customer.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ims.common.exception.DuplicateResourceException;
import com.ims.common.exception.ResourceNotFoundException;
import com.ims.common.security.ResourceOwnershipGuard;

import com.ims.customer.dto.request.CustomerCreateRequest;
import com.ims.customer.dto.response.CustomerResponse;

import com.ims.customer.entity.Customer;

import com.ims.customer.enums.KycStatus;

import com.ims.customer.mapper.CustomerMapper;
import com.ims.customer.repository.CustomerRepository;

import com.ims.insurer.repository.InsurerRepository;

@ExtendWith(MockitoExtension.class)
class CustomerServiceImplTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private InsurerRepository insurerRepository;

    @Mock
    private CustomerMapper customerMapper;

    @Mock
    private ResourceOwnershipGuard ownershipGuard;

    @InjectMocks
    private CustomerServiceImpl customerService;

    @BeforeEach
    void setUp() {

        when(ownershipGuard.isSuperAdmin())
            .thenReturn(false);

        when(ownershipGuard.currentInsurerId())
            .thenReturn(21L);
    }

    @Test
    void shouldRegisterCustomerForLoggedInInsurer() {

        CustomerCreateRequest request =
            new CustomerCreateRequest(
                null,
                "Asha Sharma",
                "ASHA@example.com",
                "9876543210",
                null,
                null,
                "FEMALE",
                "Park Street",
                "Kolkata",
                "West Bengal",
                "700016",
                "India"
            );

        Customer mappedCustomer = new Customer();

        mappedCustomer.setFullName("Asha Sharma");
        mappedCustomer.setEmail("asha@example.com");

        when(insurerRepository.existsById(21L))
            .thenReturn(true);

        when(customerRepository
                .existsByInsurerIdAndEmailIgnoreCase(
                    21L,
                    "asha@example.com"
                ))
            .thenReturn(false);

        when(customerMapper.toEntity(request))
            .thenReturn(mappedCustomer);

        when(customerRepository.save(any(Customer.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerResponse expectedResponse =
            new CustomerResponse(
                1L,
                "CUS-123456789ABC",
                21L,
                "Asha Sharma",
                "asha@example.com",
                "9876543210",
                null,
                null,
                "FEMALE",
                "Park Street",
                "Kolkata",
                "West Bengal",
                "700016",
                "India",
                KycStatus.NOT_SUBMITTED,
                null,
                com.ims.customer.enums.CustomerStatus.ACTIVE,
                null,
                null
            );

        when(customerMapper.toResponse(any(Customer.class)))
            .thenReturn(expectedResponse);

        CustomerResponse response =
            customerService.create(request);

        assertEquals(21L, response.insurerId());

        assertTrue(
            response.customerCode().startsWith("CUS-")
        );

        assertEquals(
            KycStatus.NOT_SUBMITTED,
            response.kycStatus()
        );

        verify(customerRepository)
            .save(any(Customer.class));
    }

    @Test
    void shouldRejectDuplicateEmailForSameInsurer() {

        CustomerCreateRequest request =
            new CustomerCreateRequest(
                null,
                "Asha Sharma",
                "asha@example.com",
                "9876543210",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                "India"
            );

        when(insurerRepository.existsById(21L))
            .thenReturn(true);

        when(customerRepository
                .existsByInsurerIdAndEmailIgnoreCase(
                    21L,
                    "asha@example.com"
                ))
            .thenReturn(true);

        assertThrows(
            DuplicateResourceException.class,
            () -> customerService.create(request)
        );

        verify(customerRepository, never())
            .save(any(Customer.class));
    }

    @Test
    void insurerShouldNotAccessAnotherInsurersCustomer() {

        when(customerRepository
                .findByIdAndInsurerId(99L, 21L))
            .thenReturn(Optional.empty());

        assertThrows(
            ResourceNotFoundException.class,
            () -> customerService.getById(99L)
        );

        verify(customerRepository)
            .findByIdAndInsurerId(99L, 21L);
    }
}
