
package com.ims.insurer.validation;

import java.io.IOException;
import java.util.Locale;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class InsurerDocumentValidator {

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    public String validateAndGetExtension(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a document");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "File size cannot exceed 10 MB"
            );
        }

        String originalName = file.getOriginalFilename();

        if (originalName == null || originalName.isBlank()) {
            throw new IllegalArgumentException("Invalid file name");
        }

        // Remove any supplied directory path
        String safeName = originalName.replace("\\", "/");
        safeName = safeName.substring(safeName.lastIndexOf('/') + 1);

        if (safeName.isBlank() || !safeName.contains(".")) {
            throw new IllegalArgumentException("Invalid file extension");
        }

        String extension = safeName.substring(
                safeName.lastIndexOf('.') + 1
        ).toLowerCase(Locale.ROOT);

        if (!extension.matches("pdf|jpg|jpeg|png")) {
            throw new IllegalArgumentException(
                    "Only PDF, JPG and PNG files are allowed"
            );
        }

        validateFileSignature(file, extension);

        return extension;
    }

    private void validateFileSignature(
            MultipartFile file,
            String extension) {

        try {
            byte[] bytes = file.getBytes();

            boolean valid = switch (extension) {
                case "pdf" ->
                    startsWith(bytes, new byte[]{'%', 'P', 'D', 'F', '-'});

                case "jpg", "jpeg" ->
                    bytes.length >= 3
                    && (bytes[0] & 0xFF) == 0xFF
                    && (bytes[1] & 0xFF) == 0xD8
                    && (bytes[2] & 0xFF) == 0xFF;

                case "png" ->
                    startsWith(bytes, new byte[]{
                        (byte) 0x89, 0x50, 0x4E, 0x47,
                        0x0D, 0x0A, 0x1A, 0x0A
                    });

                default -> false;
            };

            if (!valid) {
                throw new IllegalArgumentException(
                        "File content does not match its extension"
                );
            }

        } catch (IOException ex) {
            throw new IllegalArgumentException(
                    "Unable to read uploaded document"
            );
        }
    }

    private boolean startsWith(byte[] actual, byte[] expected) {

        if (actual.length < expected.length) {
            return false;
        }

        for (int i = 0; i < expected.length; i++) {
            if (actual[i] != expected[i]) {
                return false;
            }
        }

        return true;
    }

    public String getContentType(String extension) {

        return switch (extension) {
            case "pdf" -> "application/pdf";
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            default -> throw new IllegalArgumentException(
                    "Unsupported document type"
            );
        };
    }
}
