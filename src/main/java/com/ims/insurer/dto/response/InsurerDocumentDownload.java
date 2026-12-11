
package com.ims.insurer.dto.response;

import org.springframework.core.io.Resource;

public record InsurerDocumentDownload(

        Resource resource,
        String originalFileName,
        String contentType

) {}
