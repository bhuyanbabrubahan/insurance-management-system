
package com.ims.plan.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import com.ims.plan.dto.CoverageResponse;
import com.ims.plan.dto.ExclusionResponse;
import com.ims.plan.dto.PlanAuditPageResponse;
import com.ims.plan.dto.PlanPageResponse;
import com.ims.plan.dto.PlanResponse;
import com.ims.plan.enums.PlanStatus;
import com.ims.plan.enums.PremiumFrequency;
import com.ims.plan.service.PlanService;

@ExtendWith(MockitoExtension.class)
class PlanConfigurationControllerTest {

    @Mock
    private PlanService planService;

    @InjectMocks
    private PlanController planController;

    private MockMvc mockMvc;
    private LocalValidatorFactoryBean validator;

    @BeforeEach
    void setUp() {


        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
            .standaloneSetup(planController)
            .setValidator(validator)
            .build();
    }

    private CoverageResponse coverageResponse() {
        return new CoverageResponse(
            10L, 1L, "ACCIDENT", "Accident Coverage",
            "Accident protection",
            new BigDecimal("500000.00"),
            new BigDecimal("10000.00"),
            Instant.now(), Instant.now()
        );
    }

    private ExclusionResponse exclusionResponse() {
        return new ExclusionResponse(
            20L, 10L, "WAR-EXCLUSION",
            "War Risk", "War losses excluded",
            Instant.now(), Instant.now()
        );
    }

    private PlanResponse planResponse() {
        return new PlanResponse(
            1L, 5L, "MOTOR-BASIC", "Motor Basic",
            "Basic motor plan", PlanStatus.DRAFT,
            new BigDecimal("15000.00"),
            PremiumFrequency.ANNUAL,
            18, 65,
            new BigDecimal("100000.00"),
            new BigDecimal("1000000.00"),
            "Age eligibility",
            Instant.now(), Instant.now(),
            null, null, null, null
        );
    }

    @Test
    void createCoverage_shouldReturn201() throws Exception {

        when(planService.createCoverage(eq(1L), any()))
            .thenReturn(coverageResponse());

        mockMvc.perform(post("/api/v1/plans/1/coverages")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "coverageCode":"ACCIDENT",
                      "coverageName":"Accident Coverage",
                      "description":"Accident protection",
                      "coverageLimit":500000,
                      "deductibleAmount":10000
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success").value(true));

        verify(planService).createCoverage(eq(1L), any());
    }

    @Test
    void listCoverages_shouldReturn200() throws Exception {

        when(planService.listCoverages(1L))
            .thenReturn(List.of(coverageResponse()));

        mockMvc.perform(get("/api/v1/plans/1/coverages"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data[0].coverageCode")
                .value("ACCIDENT"));
    }

    @Test
    void updateCoverage_shouldReturn200() throws Exception {

        when(planService.updateCoverage(eq(1L), eq(10L), any()))
            .thenReturn(coverageResponse());

        mockMvc.perform(put("/api/v1/plans/1/coverages/10")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "coverageCode":"ACCIDENT",
                      "coverageName":"Updated Accident Coverage",
                      "description":"Updated description",
                      "coverageLimit":700000,
                      "deductibleAmount":15000
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void deleteCoverage_shouldReturn200() throws Exception {

        doNothing().when(planService).deleteCoverage(1L, 10L);

        mockMvc.perform(delete("/api/v1/plans/1/coverages/10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));

        verify(planService).deleteCoverage(1L, 10L);
    }

    @Test
    void createExclusion_shouldReturn201() throws Exception {

        when(planService.createExclusion(eq(1L), eq(10L), any()))
            .thenReturn(exclusionResponse());

        mockMvc.perform(post(
                "/api/v1/plans/1/coverages/10/exclusions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "exclusionCode":"WAR-EXCLUSION",
                      "exclusionName":"War Risk",
                      "description":"War losses excluded"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void listExclusions_shouldReturn200() throws Exception {

        when(planService.listExclusions(1L, 10L))
            .thenReturn(List.of(exclusionResponse()));

        mockMvc.perform(get(
                "/api/v1/plans/1/coverages/10/exclusions"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].exclusionCode")
                .value("WAR-EXCLUSION"));
    }

    @Test
    void updateExclusion_shouldReturn200() throws Exception {

        when(planService.updateExclusion(
                eq(1L), eq(10L), eq(20L), any()))
            .thenReturn(exclusionResponse());

        mockMvc.perform(put(
                "/api/v1/plans/1/coverages/10/exclusions/20")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "exclusionCode":"WAR-EXCLUSION",
                      "exclusionName":"Updated War Risk",
                      "description":"Updated exclusion"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void deleteExclusion_shouldReturn200() throws Exception {

        doNothing().when(planService)
            .deleteExclusion(1L, 10L, 20L);

        mockMvc.perform(delete(
                "/api/v1/plans/1/coverages/10/exclusions/20"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void configurePremium_shouldReturn200() throws Exception {

        when(planService.configurePremium(eq(1L), any()))
            .thenReturn(planResponse());

        mockMvc.perform(put("/api/v1/plans/1/premium")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "basePremium":15000,
                      "premiumFrequency":"ANNUAL"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.basePremium")
                .value(15000));
    }

    @Test
    void configureEligibility_shouldReturn200() throws Exception {

        when(planService.configureEligibility(eq(1L), any()))
            .thenReturn(planResponse());

        mockMvc.perform(put("/api/v1/plans/1/eligibility")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "minEntryAge":18,
                      "maxEntryAge":65,
                      "minSumInsured":100000,
                      "maxSumInsured":1000000,
                      "eligibilityCriteria":"Age between 18 and 65"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.minEntryAge").value(18));
    }

    @Test
    void createCoverage_withInvalidRequest_shouldReturn400()
            throws Exception {

        mockMvc.perform(post("/api/v1/plans/1/coverages")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "coverageCode":"A",
                      "coverageName":"",
                      "coverageLimit":0,
                      "deductibleAmount":-100
                    }
                    """))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(planService);
    }
    

	@Test
	void createExclusion_withInvalidRequest_shouldReturn400()
	        throws Exception {
	
	    mockMvc.perform(post(
	            "/api/v1/plans/1/coverages/10/exclusions")
	            .contentType(MediaType.APPLICATION_JSON)
	            .content("""
	                {
	                  "exclusionCode":"A",
	                  "exclusionName":""
	                }
	                """))
	        .andExpect(status().isBadRequest());
	
	    verifyNoInteractions(planService);
	}
	
	
	@Test
	void configurePremium_withInvalidRequest_shouldReturn400()
	        throws Exception {
	
	    mockMvc.perform(put("/api/v1/plans/1/premium")
	            .contentType(MediaType.APPLICATION_JSON)
	            .content("""
	                {
	                  "basePremium":0,
	                  "premiumFrequency":"ANNUAL"
	                }
	                """))
	        .andExpect(status().isBadRequest());
	
	    verifyNoInteractions(planService);
	}
	
	
	@Test
	void configureEligibility_withInvalidRequest_shouldReturn400()
	        throws Exception {
	
	    mockMvc.perform(put("/api/v1/plans/1/eligibility")
	            .contentType(MediaType.APPLICATION_JSON)
	            .content("""
	                {
	                  "minEntryAge":18,
	                  "maxEntryAge":65,
	                  "minSumInsured":100000,
	                  "maxSumInsured":1000000
	                }
	                """))
	        .andExpect(status().isBadRequest());
	
	    verifyNoInteractions(planService);
	}

	
	@Test
	void submitForApproval_shouldReturn200() throws Exception {

	    when(planService.submitForApproval(1L))
	            .thenReturn(planResponse());

	    mockMvc.perform(post("/api/v1/plans/1/submit"))
	            .andExpect(status().isOk())
	            .andExpect(jsonPath("$.success").value(true));

	    verify(planService).submitForApproval(1L);
	}
	
	@Test
	void activate_shouldReturn200() throws Exception {

	    when(planService.activate(1L))
	            .thenReturn(planResponse());

	    mockMvc.perform(post("/api/v1/plans/1/activate"))
	            .andExpect(status().isOk())
	            .andExpect(jsonPath("$.success").value(true));

	    verify(planService).activate(1L);
	}
	
	@Test
	void deactivate_shouldReturn200() throws Exception {

	    when(planService.deactivate(1L))
	            .thenReturn(planResponse());

	    mockMvc.perform(post("/api/v1/plans/1/deactivate"))
	            .andExpect(status().isOk())
	            .andExpect(jsonPath("$.success").value(true));

	    verify(planService).deactivate(1L);
	}
	
	@Test
	void decideApproval_shouldReturn200() throws Exception {

	    when(planService.decideApproval(eq(1L), any()))
	            .thenReturn(planResponse());

	    mockMvc.perform(post("/api/v1/plans/1/approval-decision")
	            .contentType(MediaType.APPLICATION_JSON)
	            .content("""
	                {
	                  "decision":"APPROVE",
	                  "remarks":"Plan configuration verified."
	                }
	                """))
	        .andExpect(status().isOk())
	        .andExpect(jsonPath("$.success").value(true));

	    verify(planService).decideApproval(eq(1L), any());
	}
	
	@Test
	void auditHistory_shouldReturn200() throws Exception {

	    PlanAuditPageResponse auditResponse =
	            new PlanAuditPageResponse(
	                    List.of(),
	                    0,
	                    10,
	                    0L,
	                    0,
	                    true
	            );

	    when(planService.auditHistory(1L, null, 0, 10))
	            .thenReturn(auditResponse);

	    mockMvc.perform(get("/api/v1/plans/1/audit-logs")
	            .param("page", "0")
	            .param("size", "10"))
	        .andExpect(status().isOk())
	        .andExpect(jsonPath("$.success").value(true))
	        .andExpect(jsonPath("$.data.page").value(0))
	        .andExpect(jsonPath("$.data.size").value(10))
	        .andExpect(jsonPath("$.data.totalElements").value(0))
	        .andExpect(jsonPath("$.data.last").value(true));

	    verify(planService).auditHistory(1L, null, 0, 10);
	}
	
	
	@Test
	void approvalQueue_shouldReturn200() throws Exception {

	    PlanPageResponse pageResponse =
	            new PlanPageResponse(
	                    List.of(planResponse()),
	                    0,
	                    10,
	                    1L,
	                    1,
	                    true
	            );

	    when(planService.approvalQueue(0, 10, "createdAt", "desc"))
	            .thenReturn(pageResponse);

	    mockMvc.perform(get("/api/v1/plans/approval-queue")
	            .param("page", "0")
	            .param("size", "10")
	            .param("sortBy", "createdAt")
	            .param("direction", "desc"))
	        .andExpect(status().isOk())
	        .andExpect(jsonPath("$.success").value(true))
	        .andExpect(jsonPath("$.data.pageNumber").value(0))
	        .andExpect(jsonPath("$.data.pageSize").value(10))
	        .andExpect(jsonPath("$.data.totalElements").value(1))
	        .andExpect(jsonPath("$.data.totalPages").value(1))
	        .andExpect(jsonPath("$.data.last").value(true))
	        .andExpect(jsonPath("$.data.content[0].planCode")
	                .value("MOTOR-BASIC"));

	    verify(planService)
	            .approvalQueue(0, 10, "createdAt", "desc");
	}
}
