package com.ims.document.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.http.HttpStatus;

import com.ims.document.dto.PolicyDocumentResponse;
import com.ims.document.enums.PolicyDocumentType;
import com.ims.document.service.PolicyDocumentService;
import com.ims.insurer.enums.DocumentVerificationStatus;

class PolicyDocumentControllerTest {

    @Mock
    private PolicyDocumentService documentService;

    private PolicyDocumentController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        controller = new PolicyDocumentController(documentService);
    }

    @Test
    void upload_shouldReturnCreatedResponse() {
        var file = new MockMultipartFile(
                "file",
                "id.pdf",
                "application/pdf",
                "%PDF-1.7".getBytes()
        );

        var expected = new PolicyDocumentResponse(
                100L, 10L, null,
                PolicyDocumentType.ID_PROOF,
                "id.pdf", "application/pdf", 8L,
                2L, null,
                DocumentVerificationStatus.PENDING,
                null, null
        );

        when(documentService.upload(
                1L, 10L, null, PolicyDocumentType.ID_PROOF, file
        )).thenReturn(expected);

        var response = controller.upload(
                1L, 10L, null, PolicyDocumentType.ID_PROOF, file
        );

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertTrue(response.getBody().success());
        assertEquals(100L, response.getBody().data().id());
    }

    @Test
    void list_shouldReturnPolicyDocuments() {
        when(documentService.getDocuments(1L, 10L, null))
                .thenReturn(List.of());

        var response = controller.list(1L, 10L, null);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().success());
        assertTrue(response.getBody().data().isEmpty());
    }
}