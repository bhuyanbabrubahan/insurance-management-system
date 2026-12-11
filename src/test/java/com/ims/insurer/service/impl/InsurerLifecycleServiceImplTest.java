package com.ims.insurer.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.insurer.dto.request.InsurerStatusChangeRequest;
import com.ims.insurer.dto.response.InsurerLifecycleResponse;
import com.ims.insurer.entity.Insurer;
import com.ims.insurer.enums.InsurerStatus;
import com.ims.insurer.repository.InsurerRepository;
import com.ims.insurer.service.InsurerAuditService;

@ExtendWith(MockitoExtension.class)
class InsurerLifecycleServiceImplTest {

    @Mock
    private InsurerRepository insurerRepository;
    
    @Mock
    private InsurerAuditService auditService;

    @InjectMocks
    private InsurerLifecycleServiceImpl lifecycleService;

    private Insurer insurer;

    @BeforeEach
    void setUp() {
        insurer = new Insurer();
        insurer.setId(1L);
        insurer.setInsurerCode("INS-1001");
        insurer.setCompanyName("ABC Insurance");
    }

    @Test
    void activateApprovedInsurerSuccessfully() {

        insurer.setStatus(InsurerStatus.APPROVED);

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        when(insurerRepository.save(any(Insurer.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        InsurerLifecycleResponse response =
            lifecycleService.activateInsurer(1L);

        assertEquals(InsurerStatus.ACTIVE, response.status());
        assertNotNull(response.statusChangedAt());
        assertEquals(
            "Insurer activated successfully.",
            response.statusRemarks()
        );

        verify(insurerRepository).save(insurer);
    }

    @Test
    void activationFailsWhenInsurerIsNotApproved() {

        insurer.setStatus(InsurerStatus.PENDING_VERIFICATION);

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        assertThrows(
            IllegalArgumentException.class,
            () -> lifecycleService.activateInsurer(1L)
        );

        verify(insurerRepository, never()).save(any());
    }

    @Test
    void suspendActiveInsurerSuccessfully() {

        insurer.setStatus(InsurerStatus.ACTIVE);

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        when(insurerRepository.save(any(Insurer.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        InsurerStatusChangeRequest request =
            new InsurerStatusChangeRequest("Compliance issue found");

        InsurerLifecycleResponse response =
            lifecycleService.suspendInsurer(1L, request);

        assertEquals(InsurerStatus.SUSPENDED, response.status());
        assertEquals(
            "Compliance issue found",
            response.statusRemarks()
        );
        assertNotNull(response.statusChangedAt());

        verify(insurerRepository).save(insurer);
    }

    @Test
    void suspensionFailsWhenInsurerIsNotActive() {

        insurer.setStatus(InsurerStatus.APPROVED);

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        InsurerStatusChangeRequest request =
            new InsurerStatusChangeRequest("Compliance issue");

        assertThrows(
            IllegalArgumentException.class,
            () -> lifecycleService.suspendInsurer(1L, request)
        );

        verify(insurerRepository, never()).save(any());
    }

    @Test
    void suspensionFailsWhenRemarksAreBlank() {

        insurer.setStatus(InsurerStatus.ACTIVE);

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        InsurerStatusChangeRequest request =
            new InsurerStatusChangeRequest("   ");

        assertThrows(
            IllegalArgumentException.class,
            () -> lifecycleService.suspendInsurer(1L, request)
        );

        verify(insurerRepository, never()).save(any());
    }

    @Test
    void reactivateSuspendedInsurerSuccessfully() {

        insurer.setStatus(InsurerStatus.SUSPENDED);

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        when(insurerRepository.save(any(Insurer.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        InsurerStatusChangeRequest request =
            new InsurerStatusChangeRequest("Compliance issue resolved");

        InsurerLifecycleResponse response =
            lifecycleService.reactivateInsurer(1L, request);

        assertEquals(InsurerStatus.ACTIVE, response.status());
        assertEquals(
            "Compliance issue resolved",
            response.statusRemarks()
        );
        assertNotNull(response.statusChangedAt());

        verify(insurerRepository).save(insurer);
    }

    @Test
    void reactivationFailsWhenInsurerIsNotSuspended() {

        insurer.setStatus(InsurerStatus.ACTIVE);

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        InsurerStatusChangeRequest request =
            new InsurerStatusChangeRequest("Issue resolved");

        assertThrows(
            IllegalArgumentException.class,
            () -> lifecycleService.reactivateInsurer(1L, request)
        );

        verify(insurerRepository, never()).save(any());
    }

    @Test
    void lifecycleOperationFailsWhenInsurerDoesNotExist() {

        when(insurerRepository.findById(99L))
            .thenReturn(Optional.empty());

        assertThrows(
            ResourceNotFoundException.class,
            () -> lifecycleService.activateInsurer(99L)
        );

        verify(insurerRepository, never()).save(any());
    }
}
