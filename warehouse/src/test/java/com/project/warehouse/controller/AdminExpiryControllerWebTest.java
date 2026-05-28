package com.project.warehouse.controller;

import com.project.warehouse.admin.expiry.api.AdminManualExpiryController;
import com.project.warehouse.shared.exception.GlobalExceptionHandler;
import com.project.warehouse.alert.scheduler.ExpiryService;
import com.project.warehouse.admin.time.application.TimeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminManualExpiryController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
@TestPropertySource(properties = "warehouse.expiry.warn-days=9")
class AdminExpiryControllerWebTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExpiryService expiryService;

    @MockitoBean
    private TimeService timeService;

    @Test
    void scanNow_shouldUseDefaultWarnDaysWhenParamMissing() throws Exception {
        when(expiryService.generateManualExpiryAlerts(9)).thenReturn(4);
        when(timeService.nowDateTime()).thenReturn(LocalDateTime.of(2026, 5, 12, 10, 0));

        mockMvc.perform(post("/api/admin/expiry/scan-now"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.queuedAlerts").value(4))
                .andExpect(jsonPath("$.warnDaysUsed").value(9))
                .andExpect(jsonPath("$.scannedAt").value("2026-05-12T10:00:00"));

        verify(expiryService).generateManualExpiryAlerts(9);
    }

    @Test
    void scanNow_shouldUseClampedWarnDaysFromParam() throws Exception {
        when(expiryService.generateManualExpiryAlerts(0)).thenReturn(2);
        when(timeService.nowDateTime()).thenReturn(LocalDateTime.of(2026, 5, 12, 11, 30));

        mockMvc.perform(post("/api/admin/expiry/scan-now").param("warnDays", "-5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.queuedAlerts").value(2))
                .andExpect(jsonPath("$.warnDaysUsed").value(0))
                .andExpect(jsonPath("$.scannedAt").value("2026-05-12T11:30:00"));

        verify(expiryService).generateManualExpiryAlerts(0);
    }
}
