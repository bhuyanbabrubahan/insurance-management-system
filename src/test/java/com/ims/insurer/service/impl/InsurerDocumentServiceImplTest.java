
package com.ims.insurer.service.impl;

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
import org.springframework.mock.web.MockMultipartFile;

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.common.storage.FileStorageService;
import com.ims.insurer.dto.response.InsurerDocumentResponse;
import com.ims.insurer.entity.Insurer;
import com.ims.insurer.entity.InsurerDocument;
import com.ims.insurer.enums.InsurerDocumentType;
import com.ims.insurer.mapper.InsurerDocumentMapper;
import com.ims.insurer.repository.InsurerDocumentRepository;
import com.ims.insurer.repository.InsurerRepository;
import com.ims.insurer.service.InsurerAuditService;
import com.ims.insurer.validation.InsurerDocumentValidator;

@ExtendWith(MockitoExtension.class)
class InsurerDocumentServiceImplTest {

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
    void shouldUploadDocumentSuccessfully() {

        Long insurerId = 1L;

        Insurer insurer = new Insurer();
        insurer.setId(insurerId);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "registration.pdf",
                "application/pdf",
                "%PDF-1.7 test document".getBytes()
        );

        when(insurerRepository.findById(insurerId))
                .thenReturn(Optional.of(insurer));

        when(documentValidator.validateAndGetExtension(file))
                .thenReturn("pdf");

        when(documentValidator.getContentType("pdf"))
                .thenReturn("application/pdf");

        when(fileStorageService.store(file, "pdf"))
                .thenReturn("abc-123.pdf");

        when(documentRepository.save(any(InsurerDocument.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InsurerDocumentResponse expectedResponse =
                mock(InsurerDocumentResponse.class);

        when(documentMapper.toResponse(any(InsurerDocument.class)))
                .thenReturn(expectedResponse);

        InsurerDocumentResponse response =
                documentService.uploadDocument(
                        insurerId,
                        InsurerDocumentType.REGISTRATION_CERTIFICATE,
                        file
                );

        assertNotNull(response);

        verify(fileStorageService).store(file, "pdf");
        verify(documentRepository).save(any(InsurerDocument.class));
        verify(documentMapper).toResponse(any(InsurerDocument.class));
    }

    @Test
    void shouldThrowExceptionWhenInsurerDoesNotExist() {

        Long insurerId = 100L;

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "registration.pdf",
                "application/pdf",
                "%PDF-1.7 test document".getBytes()
        );

        when(insurerRepository.findById(insurerId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> documentService.uploadDocument(
                        insurerId,
                        InsurerDocumentType.REGISTRATION_CERTIFICATE,
                        file
                )
        );

        verify(fileStorageService, never()).store(any(), any());
        verify(documentRepository, never()).save(any());
    }

    @Test
    void shouldNotStoreFileWhenValidationFails() {

        Long insurerId = 1L;

        Insurer insurer = new Insurer();
        insurer.setId(insurerId);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "malicious.exe",
                "application/octet-stream",
                "invalid file".getBytes()
        );

        when(insurerRepository.findById(insurerId))
                .thenReturn(Optional.of(insurer));

        when(documentValidator.validateAndGetExtension(file))
                .thenThrow(new IllegalArgumentException(
                        "Only PDF, JPG and PNG files are allowed"
                ));

        assertThrows(
                IllegalArgumentException.class,
                () -> documentService.uploadDocument(
                        insurerId,
                        InsurerDocumentType.REGISTRATION_CERTIFICATE,
                        file
                )
        );

        verify(fileStorageService, never()).store(any(), any());
        verify(documentRepository, never()).save(any());
    }
}
