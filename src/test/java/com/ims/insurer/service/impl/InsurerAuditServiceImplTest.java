package com.ims.insurer.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.insurer.entity.InsurerAuditLog;
import com.ims.insurer.repository.InsurerAuditRepository;
import com.ims.insurer.repository.InsurerRepository;

@ExtendWith(MockitoExtension.class)
class InsurerAuditServiceImplTest {

    @Mock
    private InsurerAuditRepository auditRepository;

    @Mock
    private InsurerRepository insurerRepository;

    @InjectMocks
    private InsurerAuditServiceImpl auditService;

    @Test
    void shouldSaveAuditRecord() {

        auditService.recordAudit(
            1L,
            "ACTIVATED",
            "Insurer activated",
            "{\"status\":\"APPROVED\"}",
            "{\"status\":\"ACTIVE\"}",
            null
        );

        verify(auditRepository).save(
            any(InsurerAuditLog.class)
        );
    }

    @Test
    void shouldReturnAuditHistory() {

        when(insurerRepository.existsById(1L))
            .thenReturn(true);

        InsurerAuditLog log = new InsurerAuditLog();
        log.setInsurerId(1L);
        log.setAction("ACTIVATED");
        log.setDescription("Insurer activated");

        Page<InsurerAuditLog> auditPage =
            new PageImpl<>(
                List.of(log),
                PageRequest.of(0, 10),
                1
            );

        when(auditRepository
            .findByInsurerIdOrderByCreatedAtDesc(
                eq(1L), any()
            )).thenReturn(auditPage);

        var response = auditService.getAuditHistory(
            1L, null, 0, 10
        );

        assertEquals(1, response.content().size());
        assertEquals(
            "ACTIVATED",
            response.content().get(0).action()
        );
        assertEquals(1, response.totalElements());
    }

    @Test
    void shouldFailWhenInsurerDoesNotExist() {

        when(insurerRepository.existsById(999L))
            .thenReturn(false);

        assertThrows(
            ResourceNotFoundException.class,
            () -> auditService.getAuditHistory(
                999L, null, 0, 10
            )
        );

        verify(auditRepository, never())
            .findByInsurerIdOrderByCreatedAtDesc(
                anyLong(), any()
            );
    }

    @Test
    void shouldRejectInvalidPagination() {

        when(insurerRepository.existsById(1L))
            .thenReturn(true);

        assertThrows(
            IllegalArgumentException.class,
            () -> auditService.getAuditHistory(
                1L, null, 0, 200
            )
        );
    }
}
