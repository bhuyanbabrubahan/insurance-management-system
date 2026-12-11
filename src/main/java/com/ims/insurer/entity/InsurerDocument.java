
package com.ims.insurer.entity;

import java.time.Instant;

import com.ims.common.entity.BaseEntity;
import com.ims.insurer.enums.DocumentVerificationStatus;
import com.ims.insurer.enums.InsurerDocumentType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Index;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "insurer_documents",
    indexes = {
        @Index(name = "idx_insurer_documents_insurer_id", columnList = "insurer_id"),
        @Index(name = "idx_insurer_documents_status", columnList = "verification_status")
    }
)
@Getter
@Setter
@NoArgsConstructor
public class InsurerDocument extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "insurer_id", nullable = false)
    private Insurer insurer;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false, length = 50)
    private InsurerDocumentType documentType;

    // Unique storage key, not the original filename
    @Column(name = "document_reference", nullable = false,
            unique = true, length = 255)
    private String documentReference;

    @Column(name = "original_file_name", nullable = false, length = 255)
    private String originalFileName;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "file_size", nullable = false)
    private Long fileSize;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 30)
    private DocumentVerificationStatus verificationStatus;
    
	
	@Column(name = "verification_remarks", length = 1000)
	private String verificationRemarks;
	
	@Column(name = "reviewed_at")
	private Instant reviewedAt;


    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private Instant uploadedAt;

    @PrePersist
    protected void onDocumentUpload() {
        if (uploadedAt == null) {
            uploadedAt = Instant.now();
        }
    }
}
