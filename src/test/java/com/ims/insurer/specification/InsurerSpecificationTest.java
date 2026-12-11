
package com.ims.insurer.specification;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;

import com.ims.insurer.entity.Insurer;
import com.ims.insurer.enums.InsurerStatus;
import com.ims.insurer.repository.InsurerRepository;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(
    replace = AutoConfigureTestDatabase.Replace.NONE
)
class InsurerSpecificationTest {

    @Autowired
    private InsurerRepository insurerRepository;
    
    

    private String testSuffix;

    private String abcCompany;
    private String xyzCompany;
    private String pqrCompany;

    private String abcCode;
    private String xyzCode;
    private String pqrCode;

    private String abcRegistration;
    private String xyzRegistration;
    private String pqrRegistration;

    @BeforeEach
    void setUp() {

        // Generate unique values for every test execution
        testSuffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        abcCompany = "ABC Insurance " + testSuffix;
        xyzCompany = "XYZ Insurance " + testSuffix;
        pqrCompany = "PQR Insurance " + testSuffix;

        abcCode = "INS-ABC-" + testSuffix;
        xyzCode = "INS-XYZ-" + testSuffix;
        pqrCode = "INS-PQR-" + testSuffix;

        abcRegistration = "REG-1001-" + testSuffix;
        xyzRegistration = "REG-2002-" + testSuffix;
        pqrRegistration = "REG-3003-" + testSuffix;

        Insurer insurer1 = new Insurer();
        insurer1.setCompanyName(abcCompany);
        insurer1.setInsurerCode(abcCode);
        insurer1.setRegistrationNumber(abcRegistration);
        insurer1.setAddress("Mumbai, Maharashtra");
        insurer1.setContactEmail("abc-" + testSuffix + "@test.com");
        insurer1.setContactPhone("9876543210");
        insurer1.setStatus(InsurerStatus.PENDING_VERIFICATION);

        Insurer insurer2 = new Insurer();
        insurer2.setCompanyName(xyzCompany);
        insurer2.setInsurerCode(xyzCode);
        insurer2.setRegistrationNumber(xyzRegistration);
        insurer2.setAddress("Delhi, India");
        insurer2.setContactEmail("xyz-" + testSuffix + "@test.com");
        insurer2.setContactPhone("9876543211");
        insurer2.setStatus(InsurerStatus.PENDING_VERIFICATION);

        Insurer insurer3 = new Insurer();
        insurer3.setCompanyName(pqrCompany);
        insurer3.setInsurerCode(pqrCode);
        insurer3.setRegistrationNumber(pqrRegistration);
        insurer3.setAddress("Pune, Maharashtra");
        insurer3.setContactEmail("pqr-" + testSuffix + "@test.com");
        insurer3.setContactPhone("9876543212");
        insurer3.setStatus(InsurerStatus.PENDING_VERIFICATION);

        insurerRepository.saveAll(
            List.of(insurer1, insurer2, insurer3)
        );

        insurerRepository.flush();
    }

    @Test
    void shouldSearchByKeyword() {

        var specification =
            InsurerSpecification.buildSearchSpecification(
                testSuffix, null, null, null, null
            );

        List<Insurer> result =
            insurerRepository.findAll(specification);

        assertEquals(3, result.size());
    }

    @Test
    void shouldSearchByCompanyName() {

        var specification =
            InsurerSpecification.buildSearchSpecification(
                null, xyzCompany, null, null, null
            );

        List<Insurer> result =
            insurerRepository.findAll(specification);

        assertEquals(1, result.size());
        assertEquals(
            xyzCompany,
            result.get(0).getCompanyName()
        );
    }

    @Test
    void shouldSearchByInsurerCode() {

        var specification =
            InsurerSpecification.buildSearchSpecification(
                null, null, pqrCode, null, null
            );

        List<Insurer> result =
            insurerRepository.findAll(specification);

        assertEquals(1, result.size());
        assertEquals(
            pqrCode,
            result.get(0).getInsurerCode()
        );
    }

    @Test
    void shouldSearchByRegistrationNumber() {

        var specification =
            InsurerSpecification.buildSearchSpecification(
                null, null, null, abcRegistration, null
            );

        List<Insurer> result =
            insurerRepository.findAll(specification);

        assertEquals(1, result.size());
        assertEquals(
            abcRegistration,
            result.get(0).getRegistrationNumber()
        );
    }

    @Test
    void shouldSearchByStatus() {

        var specification =
            InsurerSpecification.buildSearchSpecification(
                testSuffix,
                null,
                null,
                null,
                "PENDING_VERIFICATION"
            );

        List<Insurer> result =
            insurerRepository.findAll(specification);

        assertEquals(3, result.size());
    }

    @Test
    void shouldThrowExceptionForInvalidStatus() {

        assertThrows(
            IllegalArgumentException.class,
            () -> InsurerSpecification.buildSearchSpecification(
                null,
                null,
                null,
                null,
                "INVALID_STATUS"
            )
        );
    }

    @Test
    void shouldReturnAllInsurersWhenFiltersAreEmpty() {

        var specification =
            InsurerSpecification.buildSearchSpecification(
                testSuffix, null, null, null, null
            );

        List<Insurer> result =
            insurerRepository.findAll(specification);

        assertEquals(3, result.size());
    }

    @Test
    void shouldReturnEmptyResultForNonMatchingKeyword() {

        var specification =
            InsurerSpecification.buildSearchSpecification(
                "UNKNOWN-" + testSuffix,
                null,
                null,
                null,
                null
            );

        List<Insurer> result =
            insurerRepository.findAll(specification);

        assertTrue(result.isEmpty());
    }
}
