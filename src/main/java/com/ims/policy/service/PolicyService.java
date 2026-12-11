package com.ims.policy.service;

import com.ims.policy.dto.PolicyCreateRequest;
import com.ims.policy.dto.PolicyResponse;

public interface PolicyService {

    PolicyResponse create(PolicyCreateRequest request);

    PolicyResponse getById(Long id);
}