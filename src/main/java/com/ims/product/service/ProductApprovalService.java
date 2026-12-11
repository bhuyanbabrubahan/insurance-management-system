package com.ims.product.service;

import java.util.List;

import com.ims.product.dto.request.ProductApprovalRequest;
import com.ims.product.dto.response.ProductApprovalResponse;

public interface ProductApprovalService {

    ProductApprovalResponse submitForApproval(
            Long insurerId,
            Long productId
    );

    ProductApprovalResponse makeApprovalDecision(
            Long insurerId,
            Long productId,
            ProductApprovalRequest request
    );

    List<ProductApprovalResponse> getPendingApprovals();
}