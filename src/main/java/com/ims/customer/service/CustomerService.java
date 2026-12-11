
package com.ims.customer.service;

import com.ims.customer.dto.request.CustomerCreateRequest;
import com.ims.customer.dto.request.CustomerUpdateRequest;
import com.ims.customer.dto.request.CustomerStatusRequest;
import com.ims.customer.dto.request.KycDecisionRequest;

import com.ims.customer.dto.response.CustomerPageResponse;
import com.ims.customer.dto.response.CustomerResponse;

public interface CustomerService {

    CustomerResponse create(CustomerCreateRequest request);

    CustomerResponse getById(Long id);

    CustomerResponse update(
        Long id,
        CustomerUpdateRequest request
    );

    CustomerResponse updateKyc(
        Long id,
        KycDecisionRequest request
    );

    CustomerResponse updateStatus(
        Long id,
        CustomerStatusRequest request
    );

    CustomerPageResponse search(
        Long insurerId,
        String keyword,
        String kycStatus,
        String status,
        int page,
        int size,
        String sortBy,
        String direction
    );
}
