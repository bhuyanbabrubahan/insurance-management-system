
package com.ims.insurer.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ims.common.exception.DuplicateResourceException;
import com.ims.common.exception.ResourceNotFoundException;
import com.ims.insurer.dto.request.InsurerRequest;
import com.ims.insurer.dto.response.InsurerPageResponse;
import com.ims.insurer.dto.response.InsurerResponse;
import com.ims.insurer.entity.Insurer;
import com.ims.insurer.enums.InsurerStatus;
import com.ims.insurer.mapper.InsurerMapper;
import com.ims.insurer.repository.InsurerRepository;
import com.ims.insurer.service.InsurerAuditService;

@ExtendWith(MockitoExtension.class)
class InsurerServiceImplTest {

    @Mock
    private InsurerRepository insurerRepository;

    @Mock
    private InsurerMapper insurerMapper;

    @InjectMocks
    private InsurerServiceImpl insurerService;
    
    @Mock
    private InsurerAuditService auditService;
    
    @Mock
    private ObjectMapper objectMapper;

    @Test
    void shouldRegisterInsurerSuccessfully() {

        InsurerRequest request = new InsurerRequest(
            "ABC Insurance Limited",
            "REG-1001",
            "contact@abc.com",
            "9876543210",
            "Bengaluru"
        );

        Insurer insurer = new Insurer();
        insurer.setId(1L);
        insurer.setCompanyName("ABC Insurance Limited");
        insurer.setRegistrationNumber("REG-1001");
        insurer.setStatus(InsurerStatus.PENDING_VERIFICATION);

        when(insurerRepository.existsByRegistrationNumber("REG-1001"))
            .thenReturn(false);

        when(insurerMapper.toEntity(request))
            .thenReturn(insurer);

        when(insurerRepository.save(any(Insurer.class)))
            .thenReturn(insurer);

        when(insurerMapper.toResponse(insurer))
            .thenReturn(new InsurerResponse(
                1L,
                "INS-A1B2C3D4",
                "ABC Insurance Limited",
                "REG-1001",
                "contact@abc.com",
                "9876543210",
                "Bengaluru",
                InsurerStatus.PENDING_VERIFICATION,
                null,
                null
            ));

        InsurerResponse response =
            insurerService.registerInsurer(request);

        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals("ABC Insurance Limited", response.companyName());
        assertEquals(
            InsurerStatus.PENDING_VERIFICATION,
            response.status()
        );

        verify(insurerRepository).save(any(Insurer.class));
    }

    @Test
    void shouldThrowExceptionForDuplicateRegistration() {

        InsurerRequest request = new InsurerRequest(
            "ABC Insurance Limited",
            "REG-1001",
            "contact@abc.com",
            "9876543210",
            "Bengaluru"
        );

        when(insurerRepository.existsByRegistrationNumber("REG-1001"))
            .thenReturn(true);

        assertThrows(
            DuplicateResourceException.class,
            () -> insurerService.registerInsurer(request)
        );

        verify(insurerRepository, never()).save(any(Insurer.class));
        verify(insurerMapper, never()).toEntity(any());
    }

    @Test
    void shouldThrowExceptionWhenInsurerNotFound() {

        when(insurerRepository.findById(100L))
            .thenReturn(Optional.empty());

        assertThrows(
            ResourceNotFoundException.class,
            () -> insurerService.getInsurerById(100L)
        );

        verify(insurerRepository).findById(100L);
    }

    // Pagination Success Test
    @Test
    void shouldReturnInsurersWithPagination() {

        Insurer insurer = new Insurer();
        insurer.setId(1L);
        insurer.setCompanyName("ABC Insurance Limited");

        InsurerResponse insurerResponse = new InsurerResponse(
            1L,
            "INS-A1B2C3D4",
            "ABC Insurance Limited",
            "REG-IMS-1001",
            "contact@abc.com",
            "9876543210",
            "Bengaluru",
            InsurerStatus.PENDING_VERIFICATION,
            null,
            null
        );

        Pageable pageable = PageRequest.of(
            0,
            10,
            Sort.by(Sort.Direction.ASC, "id")
        );

        Page<Insurer> insurerPage = new PageImpl<>(
            List.of(insurer),
            pageable,
            1
        );

        when(insurerRepository.findAll(any(Pageable.class)))
            .thenReturn(insurerPage);

        when(insurerMapper.toResponse(insurer))
            .thenReturn(insurerResponse);

        InsurerPageResponse response =
            insurerService.getAllInsurers(0, 10, "id", "asc");

        assertNotNull(response);
        assertEquals(1, response.content().size());
        assertEquals(1, response.totalElements());
        assertEquals(1, response.totalPages());
        assertTrue(response.last());

        assertEquals(
            "ABC Insurance Limited",
            response.content().get(0).companyName()
        );

        verify(insurerRepository).findAll(any(Pageable.class));
        verify(insurerMapper).toResponse(insurer);
    }

    // Negative Page Test
    @Test
    void shouldThrowExceptionForNegativePage() {

        assertThrows(
            IllegalArgumentException.class,
            () -> insurerService.getAllInsurers(
                -1, 10, "id", "asc"
            )
        );

        verify(insurerRepository, never())
            .findAll(any(Pageable.class));
    }

    // Invalid Page Size Test
    @Test
    void shouldThrowExceptionForInvalidPageSize() {

        assertThrows(
            IllegalArgumentException.class,
            () -> insurerService.getAllInsurers(
                0, 101, "id", "asc"
            )
        );

        verify(insurerRepository, never())
            .findAll(any(Pageable.class));
    }

    // Invalid Sorting Field Test
    @Test
    void shouldThrowExceptionForInvalidSortField() {

        assertThrows(
            IllegalArgumentException.class,
            () -> insurerService.getAllInsurers(
                0, 10, "invalidField", "asc"
            )
        );

        verify(insurerRepository, never())
            .findAll(any(Pageable.class));
    }

    // Invalid Direction Test
    @Test
    void shouldThrowExceptionForInvalidSortDirection() {

        assertThrows(
            IllegalArgumentException.class,
            () -> insurerService.getAllInsurers(
                0, 10, "id", "invalid"
            )
        );

        verify(insurerRepository, never())
            .findAll(any(Pageable.class));
    }
    

	@Test
	void shouldSearchInsurersSuccessfully() {
	
	    Insurer insurer = new Insurer();
	    insurer.setId(1L);
	    insurer.setCompanyName("ABC Insurance Limited");
	
	    InsurerResponse insurerResponse = new InsurerResponse(
	        1L,
	        "INS-ABC12345",
	        "ABC Insurance Limited",
	        "REG-1001",
	        "contact@abc.com",
	        "9876543210",
	        "Bengaluru",
	        InsurerStatus.PENDING_VERIFICATION,
	        null,
	        null
	    );
	
	    Page<Insurer> insurerPage = new PageImpl<>(
	        List.of(insurer),
	        PageRequest.of(0, 10),
	        1
	    );
	
	    when(insurerRepository.findAll(
	        any(org.springframework.data.jpa.domain.Specification.class),
	        any(Pageable.class)
	    )).thenReturn(insurerPage);
	
	    when(insurerMapper.toResponse(insurer))
	        .thenReturn(insurerResponse);
	
	    InsurerPageResponse response =
	        insurerService.searchInsurers(
	            "ABC",
	            null,
	            null,
	            null,
	            null,
	            0,
	            10,
	            "id",
	            "asc"
	        );
	
	    assertNotNull(response);
	    assertEquals(1, response.content().size());
	    assertEquals(1, response.totalElements());
	    assertEquals(1, response.totalPages());
	    assertTrue(response.last());
	
	    verify(insurerRepository).findAll(
	        any(org.springframework.data.jpa.domain.Specification.class),
	        any(Pageable.class)
	    );
	}
	

	@Test
	void shouldSearchInsurersWithMultipleFilters() {
	
	    // Arrange
	    Insurer insurer = new Insurer();
	    insurer.setId(1L);
	    insurer.setCompanyName("ABC Insurance Limited");
	    insurer.setInsurerCode("INS-ABC12345");
	    insurer.setRegistrationNumber("REG-1001");
	    insurer.setStatus(InsurerStatus.PENDING_VERIFICATION);
	
	    InsurerResponse insurerResponse = new InsurerResponse(
	        1L,
	        "INS-ABC12345",
	        "ABC Insurance Limited",
	        "REG-1001",
	        "contact@abc.com",
	        "9876543210",
	        "Bengaluru",
	        InsurerStatus.PENDING_VERIFICATION,
	        null,
	        null
	    );
	
	    Page<Insurer> insurerPage = new PageImpl<>(
	        List.of(insurer),
	        PageRequest.of(
	            0,
	            10,
	            Sort.by(Sort.Direction.ASC, "companyName")
	        ),
	        1
	    );
	
	    when(insurerRepository.findAll(
	        any(org.springframework.data.jpa.domain.Specification.class),
	        any(Pageable.class)
	    )).thenReturn(insurerPage);
	
	    when(insurerMapper.toResponse(insurer))
	        .thenReturn(insurerResponse);
	
	    // Act
	    InsurerPageResponse response =
	        insurerService.searchInsurers(
	            "ABC",
	            "ABC Insurance",
	            null,
	            "REG-1001",
	            "PENDING_VERIFICATION",
	            0,
	            10,
	            "companyName",
	            "asc"
	        );
	
	    // Assert
	    assertNotNull(response);
	    assertEquals(1, response.content().size());
	    assertEquals(1, response.totalElements());
	    assertEquals(1, response.totalPages());
	    assertTrue(response.last());
	
	    assertEquals(
	        "ABC Insurance Limited",
	        response.content().get(0).companyName()
	    );
	
	    assertEquals(
	        "REG-1001",
	        response.content().get(0).registrationNumber()
	    );
	
	    assertEquals(
	        InsurerStatus.PENDING_VERIFICATION,
	        response.content().get(0).status()
	    );
	
	    verify(insurerRepository).findAll(
	        any(org.springframework.data.jpa.domain.Specification.class),
	        any(Pageable.class)
	    );
	
	    verify(insurerMapper).toResponse(insurer);
	}

	
	@Test
	void shouldThrowExceptionForInvalidSearchStatus() {

	    assertThrows(
	        IllegalArgumentException.class,
	        () -> insurerService.searchInsurers(
	            null,
	            null,
	            null,
	            null,
	            "INVALID_STATUS",
	            0,
	            10,
	            "id",
	            "asc"
	        )
	    );

	    verify(insurerRepository, never()).findAll(
	        any(org.springframework.data.jpa.domain.Specification.class),
	        any(Pageable.class)
	    );
	}
	
	
	
	
	@Test
	void shouldThrowExceptionForInvalidSearchPagination() {

	    assertThrows(
	        IllegalArgumentException.class,
	        () -> insurerService.searchInsurers(
	            "ABC",
	            null,
	            null,
	            null,
	            null,
	            -1,
	            10,
	            "id",
	            "asc"
	        )
	    );

	    verify(insurerRepository, never()).findAll(
	        any(org.springframework.data.jpa.domain.Specification.class),
	        any(Pageable.class)
	    );
	}
	
	@Test
	void shouldAllowNullAndEmptySearchFilters() {

	    Page<Insurer> emptyPage = new PageImpl<>(
	        List.of(),
	        PageRequest.of(0, 10),
	        0
	    );

	    when(insurerRepository.findAll(
	        any(org.springframework.data.jpa.domain.Specification.class),
	        any(Pageable.class)
	    )).thenReturn(emptyPage);

	    InsurerPageResponse response =
	        insurerService.searchInsurers(
	            null,
	            null,
	            null,
	            null,
	            null,
	            0,
	            10,
	            "id",
	            "asc"
	        );

	    assertNotNull(response);
	    assertTrue(response.content().isEmpty());
	    assertEquals(0, response.totalElements());
	    assertEquals(0, response.totalPages());
	    assertTrue(response.last());

	    verify(insurerRepository).findAll(
	        any(org.springframework.data.jpa.domain.Specification.class),
	        any(Pageable.class)
	    );
	}

}
