
package com.ims.insurer.entity;

import java.time.Instant;

import com.ims.common.entity.BaseEntity;
import com.ims.insurer.enums.InsurerStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "insurers",
    indexes = {
        @Index(name = "idx_insurer_status", columnList = "status"),
        @Index(name = "idx_insurer_company_name", columnList = "company_name")
    }
)
@Getter
@Setter
@NoArgsConstructor
public class Insurer extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "insurer_code", nullable = false, unique = true, length = 30)
    private String insurerCode;

    @Column(name = "company_name", nullable = false, length = 150)
    private String companyName;

    @Column(name = "registration_number", nullable = false, unique = true, length = 100)
    private String registrationNumber;

    @Column(name = "contact_email", nullable = false, length = 150)
    private String contactEmail;

    @Column(name = "contact_phone", nullable = false, length = 20)
    private String contactPhone;

    @Column(name = "address", nullable = false, length = 500)
    private String address;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private InsurerStatus status;
    
    @Column(name = "decision_remarks", length = 1000)
    private String decisionRemarks;

    @Column(name = "decision_at")
    private Instant decisionAt;
    

	@Column(name = "status_remarks", length = 1000)
	private String statusRemarks;
	
	@Column(name = "status_changed_at")
	private Instant statusChangedAt;

}
