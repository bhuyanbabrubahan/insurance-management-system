
package com.ims.product.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ims.product.entity.ProductDocument;

public interface ProductDocumentRepository
        extends JpaRepository<ProductDocument, Long> {

    List<ProductDocument>
        findByProduct_IdAndDeletedFalseOrderByUploadedAtDesc(
                Long productId
        );

    Optional<ProductDocument>
        findByIdAndProduct_IdAndDeletedFalse(
                Long documentId,
                Long productId
        );

    boolean existsByDocumentReference(String documentReference);
}
