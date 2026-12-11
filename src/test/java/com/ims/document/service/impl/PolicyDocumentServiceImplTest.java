package com.ims.document.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.common.security.ResourceOwnershipGuard;
import com.ims.common.storage.FileStorageService;
import com.ims.document.entity.PolicyDocument;
import com.ims.document.enums.PolicyDocumentType;
import com.ims.document.repository.PolicyDocumentRepository;
import com.ims.insurer.enums.DocumentVerificationDecision;
import com.ims.insurer.enums.DocumentVerificationStatus;
import com.ims.insurer.dto.request.DocumentVerificationRequest;
import com.ims.insurer.service.InsurerAuditService;
import com.ims.insurer.validation.InsurerDocumentValidator;
import com.ims.policy.entity.Policy;
import com.ims.policy.repository.PolicyRepository;

@ExtendWith(MockitoExtension.class)
class PolicyDocumentServiceImplTest {

    @Mock private PolicyRepository policyRepository;
    @Mock private PolicyDocumentRepository documentRepository;
    @Mock private InsurerDocumentValidator validator;
    @Mock private FileStorageService storageService;
    @Mock private ResourceOwnershipGuard ownershipGuard;
    @Mock private InsurerAuditService auditService;
    @Mock private JdbcTemplate jdbcTemplate;

    private PolicyDocumentServiceImpl service;

    private Policy policy;
    private MockMultipartFile file;

    @BeforeEach
    void setUp() {
        service = new PolicyDocumentServiceImpl(
                policyRepository,
                documentRepository,
                validator,
                storageService,
                ownershipGuard,
                auditService,
                jdbcTemplate
        );

        policy = new Policy();
        policy.setId(10L);
        policy.setInsurerId(1L);

        file = new MockMultipartFile(
                "file",
                "id-proof.pdf",
                "application/pdf",
                "%PDF-1.7 test".getBytes()
        );

        lenient().when(ownershipGuard.currentUserId()).thenReturn(2L);
        lenient().when(policyRepository.findByIdAndInsurerId(10L, 1L))
                .thenReturn(Optional.of(policy));
    }

    @Test
    void upload_shouldSavePolicyDocument() {
        when(validator.validateAndGetExtension(file)).thenReturn("pdf");
        when(validator.getContentType("pdf")).thenReturn("application/pdf");
        when(storageService.store(file, "pdf")).thenReturn("stored.pdf");

        when(documentRepository.save(any(PolicyDocument.class)))
                .thenAnswer(invocation -> {
                    PolicyDocument document = invocation.getArgument(0);
                    document.setId(100L);
                    return document;
                });

        var response = service.upload(
                1L, 10L, null, PolicyDocumentType.ID_PROOF, file
        );

        assertEquals(100L, response.id());
        assertEquals(10L, response.policyId());
        assertEquals(PolicyDocumentType.ID_PROOF, response.documentType());
        assertEquals(DocumentVerificationStatus.PENDING,
                response.verificationStatus());

        verify(storageService).store(file, "pdf");
        verify(documentRepository).save(any(PolicyDocument.class));
    }

    @Test
    void upload_shouldRejectClaimFromAnotherPolicy() {
        when(jdbcTemplate.queryForObject(
                contains("FROM claims"),
                eq(Long.class),
                eq(99L),
                eq(10L),
                eq(1L)
        )).thenReturn(0L);

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.upload(
                        1L, 10L, 99L,
                        PolicyDocumentType.ACCIDENT_REPORT,
                        file
                )
        );

        verify(storageService, never()).store(any(), anyString());
        verify(documentRepository, never()).save(any());
    }

    @Test
    void upload_shouldDeleteStoredFileWhenDatabaseSaveFails() {
        when(validator.validateAndGetExtension(file)).thenReturn("pdf");
        when(validator.getContentType("pdf")).thenReturn("application/pdf");
        when(storageService.store(file, "pdf")).thenReturn("stored.pdf");
        when(documentRepository.save(any(PolicyDocument.class)))
                .thenThrow(new RuntimeException("DB failure"));

        assertThrows(
                RuntimeException.class,
                () -> service.upload(
                        1L, 10L, null, PolicyDocumentType.ID_PROOF, file
                )
        );

        verify(storageService).delete("stored.pdf");
    }

    @Test
    void verify_shouldRejectDocumentWithoutRemarks() {
        PolicyDocument document = new PolicyDocument();
        document.setId(100L);
        document.setPolicy(policy);
        document.setVerificationStatus(DocumentVerificationStatus.PENDING);

        when(documentRepository.findByIdAndPolicy_IdAndDeletedFalse(
                100L, 10L
        )).thenReturn(Optional.of(document));

        var request = new DocumentVerificationRequest(
                DocumentVerificationDecision.REJECTED,
                " "
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.verify(1L, 10L, 100L, request)
        );

        verify(documentRepository, never()).save(any());
    }

    @Test
    void verify_shouldMarkPendingDocumentVerified() {
        PolicyDocument document = new PolicyDocument();
        document.setId(100L);
        document.setPolicy(policy);
        document.setVerificationStatus(DocumentVerificationStatus.PENDING);

        when(documentRepository.findByIdAndPolicy_IdAndDeletedFalse(
                100L, 10L
        )).thenReturn(Optional.of(document));

        when(documentRepository.save(any(PolicyDocument.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var request = new DocumentVerificationRequest(
                DocumentVerificationDecision.VERIFIED,
                "Verified"
        );

        var response = service.verify(1L, 10L, 100L, request);

        assertEquals(
                DocumentVerificationStatus.VERIFIED,
                response.verificationStatus()
        );
        assertNotNull(response.reviewedAt());
    }
}