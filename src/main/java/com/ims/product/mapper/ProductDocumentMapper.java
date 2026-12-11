
package com.ims.product.mapper;

import org.springframework.stereotype.Component;

import com.ims.product.dto.response.ProductDocumentResponse;
import com.ims.product.entity.ProductDocument;

@Component
public class ProductDocumentMapper {

    public ProductDocumentResponse toResponse(ProductDocument document) {

        return new ProductDocumentResponse(
                document.getId(),
                document.getProduct().getId(),
                document.getDocumentType(),
                document.getOriginalFileName(),
                document.getContentType(),
                document.getFileSize(),
                document.getUploadedBy(),
                document.getUploadedAt()
        );
    }
}
