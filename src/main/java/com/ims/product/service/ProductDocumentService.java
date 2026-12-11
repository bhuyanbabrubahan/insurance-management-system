
package com.ims.product.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.ims.product.dto.response.ProductDocumentDownload;
import com.ims.product.dto.response.ProductDocumentResponse;
import com.ims.product.enums.ProductDocumentType;

public interface ProductDocumentService {

    ProductDocumentResponse uploadDocument(
            Long insurerId,
            Long productId,
            ProductDocumentType documentType,
            MultipartFile file
    );

    List<ProductDocumentResponse> getProductDocuments(
            Long insurerId,
            Long productId
    );

    ProductDocumentResponse getDocument(
            Long insurerId,
            Long productId,
            Long documentId
    );

    ProductDocumentDownload downloadDocument(
            Long insurerId,
            Long productId,
            Long documentId
    );

    void deleteDocument(
            Long insurerId,
            Long productId,
            Long documentId
    );
}
