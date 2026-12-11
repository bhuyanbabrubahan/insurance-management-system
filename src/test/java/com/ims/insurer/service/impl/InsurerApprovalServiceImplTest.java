package com.ims.insurer.service.impl;

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.insurer.dto.request.InsurerRejectionRequest;
import com.ims.insurer.dto.response.InsurerDecisionResponse;
import com.ims.insurer.entity.Insurer;
import com.ims.insurer.entity.InsurerDocument;
import com.ims.insurer.enums.DocumentVerificationStatus;
import com.ims.insurer.enums.InsurerDocumentType;
import com.ims.insurer.enums.InsurerStatus;
import com.ims.insurer.repository.InsurerDocumentRepository;
import com.ims.insurer.repository.InsurerRepository;
import com.ims.insurer.service.InsurerAuditService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InsurerApprovalServiceImplTest {

    @Mock
    private InsurerRepository insurerRepository;

    @Mock
    private InsurerDocumentRepository documentRepository;

    @InjectMocks
    private InsurerApprovalServiceImpl approvalService;
    
    @Mock
    private InsurerAuditService auditService;

    private Insurer insurer;

    @BeforeEach
    void setUp() {
        insurer = new Insurer();
        insurer.setId(1L);
        insurer.setInsurerCode("INS-1001");
        insurer.setCompanyName("ABC Insurance");
        insurer.setStatus(InsurerStatus.UNDER_REVIEW);
    }

    private InsurerDocument verifiedDocument(InsurerDocumentType type) {
        InsurerDocument document = new InsurerDocument();
        document.setDocumentType(type);
        document.setVerificationStatus(
            DocumentVerificationStatus.VERIFIED
        );
        return document;
    }

    private List<InsurerDocument> allVerifiedDocuments() {
        return List.of(
            verifiedDocument(
                InsurerDocumentType.REGISTRATION_CERTIFICATE
            ),
            verifiedDocument(
                InsurerDocumentType.TAX_CERTIFICATE
            ),
            verifiedDocument(
                InsurerDocumentType.INSURANCE_LICENSE
            ),
            verifiedDocument(
                InsurerDocumentType.COMPLIANCE_CERTIFICATE
            )
        );
    }

    // 1. Successful approval

    @Test
    void approveInsurerSuccessfully() {

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        when(documentRepository.findByInsurerIdOrderByUploadedAtDesc(1L))
            .thenReturn(allVerifiedDocuments());

        when(insurerRepository.save(any(Insurer.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        InsurerDecisionResponse response =
            approvalService.approveInsurer(1L);

        assertEquals(InsurerStatus.APPROVED, response.status());
        assertNotNull(response.decisionAt());

        verify(insurerRepository).save(insurer);
    }

    // 2. Approval fails when documents are missing

    @Test
    void approvalFailsWhenRequiredDocumentIsMissing() {

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        when(documentRepository.findByInsurerIdOrderByUploadedAtDesc(1L))
            .thenReturn(List.of(
                verifiedDocument(
                    InsurerDocumentType.REGISTRATION_CERTIFICATE
                )
            ));

        assertThrows(
            IllegalArgumentException.class,
            () -> approvalService.approveInsurer(1L)
        );

        verify(insurerRepository, never()).save(any());
    }

    // 3. Successful rejection

    @Test
    void rejectInsurerSuccessfully() {

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        when(insurerRepository.save(any(Insurer.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        InsurerRejectionRequest request =
            new InsurerRejectionRequest(
                "License document is invalid"
            );

        InsurerDecisionResponse response =
            approvalService.rejectInsurer(1L, request);

        assertEquals(InsurerStatus.REJECTED, response.status());

        assertEquals(
            "License document is invalid",
            response.decisionRemarks()
        );

        assertNotNull(response.decisionAt());

        verify(insurerRepository).save(insurer);
    }

    // 4. Rejection fails when remarks are blank

    @Test
    void rejectFailsWhenRemarksAreBlank() {

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        InsurerRejectionRequest request =
            new InsurerRejectionRequest("   ");

        assertThrows(
            IllegalArgumentException.class,
            () -> approvalService.rejectInsurer(1L, request)
        );

        verify(insurerRepository, never()).save(any());
    }

    // 5. Insurer does not exist

    @Test
    void decisionFailsWhenInsurerDoesNotExist() {

        when(insurerRepository.findById(99L))
            .thenReturn(Optional.empty());

        assertThrows(
            ResourceNotFoundException.class,
            () -> approvalService.approveInsurer(99L)
        );

        verify(insurerRepository, never()).save(any());
    }

    // 6. Already approved insurer cannot be approved again

    @Test
    void decisionFailsWhenInsurerIsAlreadyApproved() {

        insurer.setStatus(InsurerStatus.APPROVED);

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        assertThrows(
            IllegalArgumentException.class,
            () -> approvalService.approveInsurer(1L)
        );

        verify(documentRepository, never())
            .findByInsurerIdOrderByUploadedAtDesc(1L);

        verify(insurerRepository, never()).save(any());
    }

    // 7. Successful resubmission

    @Test
    void resubmitInsurerSuccessfully() {

        insurer.setStatus(InsurerStatus.REJECTED);
        insurer.setDecisionRemarks("Tax certificate is invalid");

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        when(insurerRepository.save(any(Insurer.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        InsurerDecisionResponse response =
            approvalService.resubmitInsurer(1L);

        assertEquals(
            InsurerStatus.PENDING_VERIFICATION,
            response.status()
        );

        // Previous rejection remarks should remain available
        assertEquals(
            "Tax certificate is invalid",
            response.decisionRemarks()
        );

        verify(insurerRepository).save(insurer);
    }

    // 8. Resubmission fails for non-rejected insurer

    @Test
    void resubmissionFailsWhenInsurerIsNotRejected() {

        insurer.setStatus(InsurerStatus.ACTIVE);

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        assertThrows(
            IllegalArgumentException.class,
            () -> approvalService.resubmitInsurer(1L)
        );

        verify(insurerRepository, never()).save(any());
    }

    // 9. Resubmission fails when insurer does not exist

    @Test
    void resubmissionFailsWhenInsurerDoesNotExist() {

        when(insurerRepository.findById(99L))
            .thenReturn(Optional.empty());

        assertThrows(
            ResourceNotFoundException.class,
            () -> approvalService.resubmitInsurer(99L)
        );

        verify(insurerRepository, never()).save(any());
    }

    // 10. Rejected insurer cannot be approved directly

    @Test
    void approvalFailsWhenInsurerIsRejected() {

        insurer.setStatus(InsurerStatus.REJECTED);

        when(insurerRepository.findById(1L))
            .thenReturn(Optional.of(insurer));

        assertThrows(
            IllegalArgumentException.class,
            () -> approvalService.approveInsurer(1L)
        );

        verify(documentRepository, never())
            .findByInsurerIdOrderByUploadedAtDesc(1L);

        verify(insurerRepository, never()).save(any());
    }
}
