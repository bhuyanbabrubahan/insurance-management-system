
package com.ims.insurer.service;

import com.ims.insurer.dto.request.InsurerRequest;
import com.ims.insurer.dto.request.InsurerUpdateRequest;
import com.ims.insurer.dto.response.InsurerPageResponse;
import com.ims.insurer.dto.response.InsurerResponse;

public interface InsurerService {

	InsurerResponse registerInsurer(InsurerRequest request);

	InsurerResponse getInsurerById(Long id);

	InsurerPageResponse getAllInsurers(
	        int page,
	        int size,
	        String sortBy,
	        String direction
	    );
	
	InsurerPageResponse searchInsurers(
	        String keyword,
	        String companyName,
	        String insurerCode,
	        String registrationNumber,
	        String status,
	        int page,
	        int size,
	        String sortBy,
	        String direction
	    );
	
	InsurerResponse updateInsurer(Long id, InsurerUpdateRequest request);
}
