
package com.ims.product.dto.response;

import org.springframework.core.io.Resource;

public record ProductDocumentDownload(
        Resource resource,
        String originalFileName,
        String contentType
) {
}
