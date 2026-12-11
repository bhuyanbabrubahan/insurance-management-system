package com.ims.document.entity;

import java.time.Instant;

import com.ims.common.entity.BaseEntity;
import com.ims.document.enums.PolicyDocumentType;
import com.ims.insurer.enums.DocumentVerificationStatus;
import com.ims.policy.entity.Policy;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "policy_documents",
    indexes = {
        @Index(
            name = "idx_policy_documents_policy",
            columnList = "policy_id, is_deleted, uploaded_at"
        ),
        @Index(
            name = "idx_policy_documents_claim",
            columnList = "claim_id"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class PolicyDocument extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "policy_id", nullable = false)
    private Policy policy;

    // Nullable: policy/customer documents may not belong to a claim.
    @Column(name = "claim_id")
    private Long claimId;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false, length = 50)
    private PolicyDocumentType documentType;

    @Column(
        name = "document_reference",
        nullable = false,
        unique = true,
        length = 255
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

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 30)
    private DocumentVerificationStatus verificationStatus =
            DocumentVerificationStatus.PENDING;

    @Column(name = "verification_remarks", length = 1000)
    private String verificationRemarks;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "is_deleted", nullable = false)
    private boolean deleted;

    @PrePersist
    protected void onDocumentCreate() {
        super.onCreate();

        if (uploadedAt == null) {
            uploadedAt = Instant.now();
        }

        if (verificationStatus == null) {
            verificationStatus = DocumentVerificationStatus.PENDING;
        }
    }
}