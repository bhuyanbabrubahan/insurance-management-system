
package com.ims.insurer.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.ims.insurer.entity.Insurer;

public interface InsurerRepository 
						extends JpaRepository<Insurer, Long>, 
										JpaSpecificationExecutor<Insurer> {

	boolean existsByRegistrationNumber(String registrationNumber);

	boolean existsByInsurerCode(String insurerCode);
	

	boolean existsByRegistrationNumberAndIdNot(
	        String registrationNumber,
	        Long id
	);


}
