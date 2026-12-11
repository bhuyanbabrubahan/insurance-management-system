
package com.ims.customer.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.ims.customer.entity.Customer;

public interface CustomerRepository extends JpaRepository<Customer, Long>, JpaSpecificationExecutor<Customer> {

	boolean existsByInsurerIdAndEmailIgnoreCase(Long insurerId, String email);

	boolean existsByInsurerIdAndEmailIgnoreCaseAndIdNot(Long insurerId, String email, Long id);

	Optional<Customer> findByIdAndInsurerId(Long id, Long insurerId);
}
