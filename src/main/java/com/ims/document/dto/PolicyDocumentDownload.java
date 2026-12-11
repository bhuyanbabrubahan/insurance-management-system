package com.ims.document.dto;

import org.springframework.core.io.Resource;

public record PolicyDocumentDownload(
        Resource resource,
        String originalFileName,
        String contentType
) {
}