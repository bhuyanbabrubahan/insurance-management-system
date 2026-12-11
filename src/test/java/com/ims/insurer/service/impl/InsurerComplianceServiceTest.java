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

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.common.storage.FileStorageService;
import com.ims.insurer.dto.request.DocumentVerificationRequest;
import com.ims.insurer.dto.response.InsurerDocumentResponse;
import com.ims.insurer.entity.Insurer;
import com.ims.insurer.entity.InsurerDocument;
import com.ims.insurer.enums.DocumentVerificationDecision;
import com.ims.insurer.enums.DocumentVerificationStatus;
import com.ims.insurer.mapper.InsurerDocumentMapper;
import com.ims.insurer.repository.InsurerDocumentRepository;
import com.ims.insurer.repository.InsurerRepository;
import com.ims.insurer.service.InsurerAuditService;
import com.ims.insurer.validation.InsurerDocumentValidator;

@ExtendWith(MockitoExtension.class)
class InsurerComplianceServiceTest {

    @Mock
    private InsurerRepository insurerRepository;

    @Mock
    private InsurerDocumentRepository documentRepository;

    @Mock
    private InsurerDocumentMapper documentMapper;

    @Mock
    private InsurerDocumentValidator documentValidator;

    @Mock
    private FileStorageService fileStorageService;
    
    @Mock
    private InsurerAuditService auditService;

    @InjectMocks
    private InsurerDocumentServiceImpl documentService;

    @Test
    void shouldVerifyDocumentSuccessfully() {

        Insurer insurer = new Insurer();
        insurer.setId(1L);

        InsurerDocument document = new InsurerDocument();
        document.setId(10L);
        document.setInsurer(insurer);
        document.setVerificationStatus(
                DocumentVerificationStatus.PENDING
        );

        DocumentVerificationRequest request =
                new DocumentVerificationRequest(
                        DocumentVerificationDecision.VERIFIED,
                        "Registration certificate is valid"
                );

        when(documentRepository.findByIdAndInsurerId(10L, 1L))
                .thenReturn(Optional.of(document));

        when(documentRepository.save(any(InsurerDocument.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InsurerDocumentResponse expectedResponse =
                mock(InsurerDocumentResponse.class);

        when(documentMapper.toResponse(document))
                .thenReturn(expectedResponse);

        InsurerDocumentResponse response =
                documentService.verifyDocument(1L, 10L, request);

        assertNotNull(response);

        assertEquals(
                DocumentVerificationStatus.VERIFIED,
                document.getVerificationStatus()
        );

        assertEquals(
                "Registration certificate is valid",
                document.getVerificationRemarks()
        );

        assertNotNull(document.getReviewedAt());

        verify(documentRepository).save(document);
    }

    @Test
    void shouldRejectDocumentSuccessfully() {

        Insurer insurer = new Insurer();
        insurer.setId(1L);

        InsurerDocument document = new InsurerDocument();
        document.setId(10L);
        document.setInsurer(insurer);
        document.setVerificationStatus(
                DocumentVerificationStatus.PENDING
        );

        DocumentVerificationRequest request =
                new DocumentVerificationRequest(
                        DocumentVerificationDecision.REJECTED,
                        "Registration certificate is expired"
                );

        when(documentRepository.findByIdAndInsurerId(10L, 1L))
                .thenReturn(Optional.of(document));

        when(documentRepository.save(any(InsurerDocument.class)))
                .thenReturn(document);

        InsurerDocumentResponse expectedResponse =
                mock(InsurerDocumentResponse.class);

        when(documentMapper.toResponse(document))
                .thenReturn(expectedResponse);

        InsurerDocumentResponse response =
                documentService.verifyDocument(1L, 10L, request);

        assertNotNull(response);

        assertEquals(
                DocumentVerificationStatus.REJECTED,
                document.getVerificationStatus()
        );

        assertEquals(
                "Registration certificate is expired",
                document.getVerificationRemarks()
        );

        verify(documentRepository).save(document);
    }

    @Test
    void shouldThrowExceptionWhenDocumentNotFound() {

        when(documentRepository.findByIdAndInsurerId(10L, 1L))
                .thenReturn(Optional.empty());

        DocumentVerificationRequest request =
                new DocumentVerificationRequest(
                        DocumentVerificationDecision.VERIFIED,
                        "Valid document"
                );

        assertThrows(
                ResourceNotFoundException.class,
                () -> documentService.verifyDocument(1L, 10L, request)
        );

        verify(documentRepository, never()).save(any());
    }

    @Test
    void shouldNotAllowReviewingAlreadyVerifiedDocument() {

        Insurer insurer = new Insurer();
        insurer.setId(1L);

        InsurerDocument document = new InsurerDocument();
        document.setId(10L);
        document.setInsurer(insurer);
        document.setVerificationStatus(
                DocumentVerificationStatus.VERIFIED
        );

        when(documentRepository.findByIdAndInsurerId(10L, 1L))
                .thenReturn(Optional.of(document));

        DocumentVerificationRequest request =
                new DocumentVerificationRequest(
                        DocumentVerificationDecision.REJECTED,
                        "Trying to reject again"
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> documentService.verifyDocument(1L, 10L, request)
        );

        verify(documentRepository, never()).save(any());
    }

    @Test
    void shouldRequireRemarksForRejectedDocument() {

        Insurer insurer = new Insurer();
        insurer.setId(1L);

        InsurerDocument document = new InsurerDocument();
        document.setId(10L);
        document.setInsurer(insurer);
        document.setVerificationStatus(
                DocumentVerificationStatus.PENDING
        );

        when(documentRepository.findByIdAndInsurerId(10L, 1L))
                .thenReturn(Optional.of(document));

        DocumentVerificationRequest request =
                new DocumentVerificationRequest(
                        DocumentVerificationDecision.REJECTED,
                        " "
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> documentService.verifyDocument(1L, 10L, request)
        );

        verify(documentRepository, never()).save(any());
    }
}
