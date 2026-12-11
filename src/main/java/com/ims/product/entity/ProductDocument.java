
package com.ims.product.entity;

import java.time.Instant;

import com.ims.common.entity.BaseEntity;
import com.ims.product.enums.ProductDocumentType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "product_documents",
    indexes = {
        @Index(
            name = "idx_product_documents_product",
            columnList = "product_id, is_deleted"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class ProductDocument extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private InsuranceProduct product;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false, length = 50)
    private ProductDocumentType documentType;

    @Column(
        name = "document_reference",
        nullable = false,
        unique = true
    )
    private String documentReference;

    @Column(name = "original_file_name", nullable = false)
    private String originalFileName;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "file_size", nullable = false)
    private Long fileSize;

    @Column(name = "uploaded_by")
    private Long uploadedBy;

    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private Instant uploadedAt;

    @Column(name = "is_deleted", nullable = false)
    private boolean deleted = false;

    @PrePersist
    protected void onDocumentCreate() {

        // Initialize BaseEntity timestamps
        super.onCreate();

        // Initialize document upload timestamp
        if (uploadedAt == null) {
            uploadedAt = Instant.now();
        }
    }
}
