package com.ims.insurer.service;

import com.ims.insurer.dto.request.InsurerStatusChangeRequest;
import com.ims.insurer.dto.response.InsurerLifecycleResponse;

public interface InsurerLifecycleService {

    InsurerLifecycleResponse activateInsurer(Long insurerId);

    InsurerLifecycleResponse suspendInsurer(
        Long insurerId,
        InsurerStatusChangeRequest request
    );

    InsurerLifecycleResponse reactivateInsurer(
        Long insurerId,
        InsurerStatusChangeRequest request
    );
}
