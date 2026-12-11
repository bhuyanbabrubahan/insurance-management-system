
package com.ims.plan.dto;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.ConstraintViolation;

class PlanRequestValidationTest {

    private Validator validator;
    private ValidatorFactory factory;

    @BeforeEach
    void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterEach
    void tearDown() {
        if (factory != null) {
            factory.close();
        }
    }

    @Test
    void validPlanRequestShouldPassValidation() {

        PlanRequest request = new PlanRequest(
                "MOTOR-BASIC",
                "Motor Basic Plan",
                "Basic insurance plan"
        );

        Set<ConstraintViolation<PlanRequest>> violations =
                validator.validate(request);

        assertTrue(violations.isEmpty());
    }

    @Test
    void blankPlanCodeShouldFailValidation() {

        PlanRequest request = new PlanRequest(
                "",
                "Motor Basic Plan",
                "Description"
        );

        Set<ConstraintViolation<PlanRequest>> violations =
                validator.validate(request);

        assertTrue(
                violations.stream()
                        .anyMatch(v -> v.getPropertyPath()
                                .toString().equals("planCode"))
        );
    }

    @Test
    void invalidPlanCodeFormatShouldFailValidation() {

        PlanRequest request = new PlanRequest(
                "MO",
                "Motor Basic Plan",
                "Description"
        );

        Set<ConstraintViolation<PlanRequest>> violations =
                validator.validate(request);

        assertTrue(
                violations.stream()
                        .anyMatch(v -> v.getPropertyPath()
                                .toString().equals("planCode"))
        );
    }

    @Test
    void blankPlanNameShouldFailValidation() {

        PlanRequest request = new PlanRequest(
                "MOTOR-BASIC",
                " ",
                "Description"
        );

        Set<ConstraintViolation<PlanRequest>> violations =
                validator.validate(request);

        assertTrue(
                violations.stream()
                        .anyMatch(v -> v.getPropertyPath()
                                .toString().equals("planName"))
        );
    }

    @Test
    void nullPlanCodeShouldFailValidation() {

        PlanRequest request = new PlanRequest(
                null,
                "Motor Basic Plan",
                "Description"
        );

        Set<ConstraintViolation<PlanRequest>> violations =
                validator.validate(request);

        assertTrue(
                violations.stream()
                        .anyMatch(v -> v.getPropertyPath()
                                .toString().equals("planCode"))
        );
    }
}
