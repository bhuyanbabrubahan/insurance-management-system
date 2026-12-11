
package com.ims.insurer.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class InsurerDocumentValidatorTest {

    private InsurerDocumentValidator validator;

    @BeforeEach
    void setUp() {
        validator = new InsurerDocumentValidator();
    }

    @Test
    void shouldAcceptValidPdf() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "policy.pdf",
                "application/pdf",
                "%PDF-1.7 test content".getBytes()
        );

        assertEquals(
                "pdf",
                validator.validateAndGetExtension(file)
        );

        assertEquals(
                "application/pdf",
                validator.getContentType("pdf")
        );
    }

    @Test
    void shouldRejectIncorrectPdfSignature() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "policy.pdf",
                "application/pdf",
                "not a pdf".getBytes()
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateAndGetExtension(file)
        );
    }

    @Test
    void shouldRejectUnsupportedFileExtension() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "malware.exe",
                "application/octet-stream",
                "test".getBytes()
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateAndGetExtension(file)
        );
    }

    @Test
    void shouldRejectFileLargerThanTenMb() {

        byte[] content = new byte[10 * 1024 * 1024 + 1];

        content[0] = '%';
        content[1] = 'P';
        content[2] = 'D';
        content[3] = 'F';
        content[4] = '-';

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "large.pdf",
                "application/pdf",
                content
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateAndGetExtension(file)
        );
    }
}
