
package com.ims.insurer.mapper;

import org.springframework.stereotype.Component;

import com.ims.insurer.dto.request.InsurerRequest;
import com.ims.insurer.dto.response.InsurerResponse;
import com.ims.insurer.entity.Insurer;

@Component
public class InsurerMapper {

    public Insurer toEntity(InsurerRequest request) {

        Insurer insurer = new Insurer();

        insurer.setCompanyName(request.companyName());
        insurer.setRegistrationNumber(request.registrationNumber());
        insurer.setContactEmail(request.contactEmail());
        insurer.setContactPhone(request.contactPhone());
        insurer.setAddress(request.address());

        return insurer;
    }

    public InsurerResponse toResponse(Insurer insurer) {

        return new InsurerResponse(
            insurer.getId(),
            insurer.getInsurerCode(),
            insurer.getCompanyName(),
            insurer.getRegistrationNumber(),
            insurer.getContactEmail(),
            insurer.getContactPhone(),
            insurer.getAddress(),
            insurer.getStatus(),
            insurer.getCreatedAt(),
            insurer.getUpdatedAt()
        );
    }
}
