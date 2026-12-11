
package com.ims.report.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.ims.report.dto.DashboardReportResponse;
import com.ims.report.service.ReportService;

@ExtendWith(MockitoExtension.class)
class ReportControllerTest {

    @Mock
    private ReportService reportService;

    private ReportController controller;

    @BeforeEach
    void setUp() {
        controller = new ReportController(reportService);
    }

    @Test
    void dashboard_shouldReturnSuccessfulApiResponse() {

        DashboardReportResponse dashboard =
                new DashboardReportResponse(
                        10, 7, 1, 2,
                        8, 6, new BigDecimal("80000"),
                        7, 5, 1, new BigDecimal("50000"),
                        3, 1, new BigDecimal("30000"),
                        new BigDecimal("10000")
                );

        when(reportService.dashboard(1L))
                .thenReturn(dashboard);

        var response = controller.dashboard(1L);

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());

        assertNotNull(response.getBody());
        assertTrue(response.getBody().success());

        DashboardReportResponse actual =
                response.getBody().data();

        assertNotNull(actual);
        assertEquals(10L, actual.totalPolicies());
        assertEquals(7L, actual.activePolicies());
        assertEquals(3L, actual.totalClaims());

        verify(reportService).dashboard(1L);
    }
}
