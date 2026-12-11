
package com.ims.customer.dto.response;

import java.util.List;

public record CustomerPageResponse(

    List<CustomerResponse> content,
    int pageNumber,
    int pageSize,
    long totalElements,
    int totalPages,
    boolean last

) {
}
