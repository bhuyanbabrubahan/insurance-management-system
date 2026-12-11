
package com.ims.insurer.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ims.insurer.entity.InsurerDocument;
import com.ims.insurer.enums.DocumentVerificationStatus;

public interface InsurerDocumentRepository
        extends JpaRepository<InsurerDocument, Long> {

    List<InsurerDocument> findByInsurerIdOrderByUploadedAtDesc(
            Long insurerId
    );

    Optional<InsurerDocument> findByIdAndInsurerId(
            Long documentId,
            Long insurerId
    );
    

	List<InsurerDocument> findByVerificationStatusOrderByUploadedAtAsc(
	        DocumentVerificationStatus verificationStatus
	);
	

	List<InsurerDocument> findByInsurerId(Long insurerId);


}
