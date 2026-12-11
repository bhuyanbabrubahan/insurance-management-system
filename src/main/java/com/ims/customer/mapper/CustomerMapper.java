
package com.ims.customer.mapper;

import java.util.Locale;

import org.springframework.stereotype.Component;

import com.ims.customer.dto.request.CustomerCreateRequest;
import com.ims.customer.dto.request.CustomerUpdateRequest;
import com.ims.customer.dto.response.CustomerResponse;
import com.ims.customer.entity.Customer;

@Component
public class CustomerMapper {

    public Customer toEntity(CustomerCreateRequest request) {

        Customer customer = new Customer();

        customer.setFullName(request.fullName().trim());

        customer.setEmail(
            request.email().trim().toLowerCase(Locale.ROOT)
        );

        customer.setPhone(request.phone().trim());

        customer.setAlternatePhone(
            trimToNull(request.alternatePhone())
        );

        customer.setDateOfBirth(request.dateOfBirth());

        customer.setGender(
            trimToNull(request.gender())
        );

        customer.setAddress(
            trimToNull(request.address())
        );

        customer.setCity(
            trimToNull(request.city())
        );

        customer.setState(
            trimToNull(request.state())
        );

        customer.setPostalCode(
            trimToNull(request.postalCode())
        );

        customer.setCountry(
            trimToNull(request.country())
        );

        return customer;
    }

    public void update(
            Customer customer,
            CustomerUpdateRequest request) {

        customer.setFullName(request.fullName().trim());

        customer.setEmail(
            request.email().trim().toLowerCase(Locale.ROOT)
        );

        customer.setPhone(request.phone().trim());

        customer.setAlternatePhone(
            trimToNull(request.alternatePhone())
        );

        customer.setDateOfBirth(request.dateOfBirth());

        customer.setGender(
            trimToNull(request.gender())
        );

        customer.setAddress(
            trimToNull(request.address())
        );

        customer.setCity(
            trimToNull(request.city())
        );

        customer.setState(
            trimToNull(request.state())
        );

        customer.setPostalCode(
            trimToNull(request.postalCode())
        );

        customer.setCountry(
            trimToNull(request.country())
        );
    }

    public CustomerResponse toResponse(Customer customer) {

        return new CustomerResponse(

            customer.getId(),
            customer.getCustomerCode(),
            customer.getInsurerId(),

            customer.getFullName(),
            customer.getEmail(),
            customer.getPhone(),
            customer.getAlternatePhone(),

            customer.getDateOfBirth(),
            customer.getGender(),

            customer.getAddress(),
            customer.getCity(),
            customer.getState(),
            customer.getPostalCode(),
            customer.getCountry(),

            customer.getKycStatus(),
            customer.getKycRemarks(),

            customer.getStatus(),

            customer.getCreatedAt(),
            customer.getUpdatedAt()
        );
    }

    private String trimToNull(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}
