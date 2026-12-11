
package com.ims.customer.entity;

import java.time.LocalDate;

import com.ims.common.entity.BaseEntity;
import com.ims.customer.enums.CustomerStatus;
import com.ims.customer.enums.KycStatus;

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
    name = "customers",
    indexes = {
        @Index(name = "idx_customer_insurer", columnList = "insurer_id"),
        @Index(name = "idx_customer_name", columnList = "full_name"),
        @Index(name = "idx_customer_phone", columnList = "phone"),
        @Index(name = "idx_customer_kyc", columnList = "kyc_status"),
        @Index(name = "idx_customer_status", columnList = "customer_status")
    }
)
@Getter
@Setter
@NoArgsConstructor
public class Customer extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
        name = "customer_code",
        nullable = false,
        unique = true,
        length = 40
    )
    private String customerCode;

    @Column(name = "insurer_id", nullable = false)
    private Long insurerId;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(nullable = false, length = 150)
    private String email;

    @Column(nullable = false, length = 20)
    private String phone;

    @Column(name = "alternate_phone", length = 20)
    private String alternatePhone;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(length = 20)
    private String gender;

    @Column(length = 500)
    private String address;

    @Column(length = 100)
    private String city;

    @Column(length = 100)
    private String state;

    @Column(name = "postal_code", length = 20)
    private String postalCode;

    @Column(length = 100)
    private String country;

    @Enumerated(EnumType.STRING)
    @Column(name = "kyc_status", nullable = false, length = 30)
    private KycStatus kycStatus = KycStatus.NOT_SUBMITTED;

    @Column(name = "kyc_remarks", length = 1000)
    private String kycRemarks;

    @Enumerated(EnumType.STRING)
    @Column(name = "customer_status", nullable = false, length = 20)
    private CustomerStatus status = CustomerStatus.ACTIVE;
}
