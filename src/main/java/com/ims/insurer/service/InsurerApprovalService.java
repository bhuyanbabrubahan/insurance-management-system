package com.ims.insurer.service;

import com.ims.insurer.dto.request.InsurerRejectionRequest;
import com.ims.insurer.dto.response.InsurerDecisionResponse;

public interface InsurerApprovalService {

    InsurerDecisionResponse approveInsurer(Long insurerId);

    InsurerDecisionResponse rejectInsurer(
        Long insurerId,
        InsurerRejectionRequest request
    );
    

    InsurerDecisionResponse resubmitInsurer(Long insurerId);

}
