package com.ims.document.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ims.document.entity.PolicyDocument;

public interface PolicyDocumentRepository
        extends JpaRepository<PolicyDocument, Long> {

    List<PolicyDocument>
    findByPolicy_IdAndDeletedFalseOrderByUploadedAtDesc(Long policyId);

    List<PolicyDocument>
    findByPolicy_IdAndClaimIdAndDeletedFalseOrderByUploadedAtDesc(
            Long policyId,
            Long claimId
    );

    Optional<PolicyDocument>
    findByIdAndPolicy_IdAndDeletedFalse(
            Long documentId,
            Long policyId
    );
}