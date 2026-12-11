
package com.ims.insurer.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ims.common.exception.DuplicateResourceException;
import com.ims.common.exception.ResourceNotFoundException;
import com.ims.insurer.dto.request.InsurerUpdateRequest;
import com.ims.insurer.dto.response.InsurerResponse;
import com.ims.insurer.entity.Insurer;
import com.ims.insurer.enums.InsurerStatus;
import com.ims.insurer.mapper.InsurerMapper;
import com.ims.insurer.repository.InsurerRepository;
import com.ims.insurer.service.InsurerAuditService;

@ExtendWith(MockitoExtension.class)
class InsurerProfileUpdateTest {

    @Mock
    private InsurerRepository insurerRepository;

    @Mock
    private InsurerMapper insurerMapper;

    @Mock
    private InsurerAuditService auditService;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private InsurerServiceImpl insurerService;

    @Test
    void shouldUpdateInsurerSuccessfully() {

        Long id = 1L;

        Insurer insurer = new Insurer();
        insurer.setId(id);
        insurer.setInsurerCode("INS-ABC123");
        insurer.setCompanyName("ABC Insurance");
        insurer.setRegistrationNumber("REG-1001");
        insurer.setContactEmail("old@gmail.com");
        insurer.setContactPhone("9876543210");
        insurer.setAddress("Bhubaneswar");
        insurer.setStatus(InsurerStatus.ACTIVE);

        InsurerUpdateRequest request = new InsurerUpdateRequest(
                "ABC General Insurance",
                "REG-1002",
                "new@gmail.com",
                "9123456780",
                "Bengaluru"
        );

        when(insurerRepository.findById(id))
                .thenReturn(Optional.of(insurer));

        when(insurerRepository.existsByRegistrationNumberAndIdNot(
                "REG-1002", id)).thenReturn(false);

        when(insurerRepository.save(any(Insurer.class)))
                .thenReturn(insurer);

        InsurerResponse expectedResponse = mock(InsurerResponse.class);

        when(insurerMapper.toResponse(insurer))
                .thenReturn(expectedResponse);

        InsurerResponse actualResponse =
                insurerService.updateInsurer(id, request);

        assertNotNull(actualResponse);

        assertEquals("ABC General Insurance", insurer.getCompanyName());
        assertEquals("REG-1002", insurer.getRegistrationNumber());
        assertEquals("new@gmail.com", insurer.getContactEmail());
        assertEquals("9123456780", insurer.getContactPhone());
        assertEquals("Bengaluru", insurer.getAddress());

        // Insurer identity and status must remain unchanged
        assertEquals("INS-ABC123", insurer.getInsurerCode());
        assertEquals(InsurerStatus.ACTIVE, insurer.getStatus());

        verify(insurerRepository).save(insurer);
        verify(insurerMapper).toResponse(insurer);
    }

    @Test
    void shouldThrowExceptionWhenInsurerNotFound() {

        Long id = 100L;

        InsurerUpdateRequest request = new InsurerUpdateRequest(
                "ABC Insurance",
                "REG-1001",
                "abc@gmail.com",
                "9876543210",
                "Bhubaneswar"
        );

        when(insurerRepository.findById(id))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> insurerService.updateInsurer(id, request)
        );

        verify(insurerRepository, never()).save(any());
    }

    @Test
    void shouldThrowExceptionForDuplicateRegistrationNumber() {

        Long id = 1L;

        Insurer insurer = new Insurer();
        insurer.setId(id);
        insurer.setRegistrationNumber("REG-1001");

        InsurerUpdateRequest request = new InsurerUpdateRequest(
                "ABC Insurance",
                "REG-2000",
                "abc@gmail.com",
                "9876543210",
                "Bhubaneswar"
        );

        when(insurerRepository.findById(id))
                .thenReturn(Optional.of(insurer));

        when(insurerRepository.existsByRegistrationNumberAndIdNot(
                "REG-2000", id)).thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> insurerService.updateInsurer(id, request)
        );

        verify(insurerRepository, never()).save(any());
    }
}
