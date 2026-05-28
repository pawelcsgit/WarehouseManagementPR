package com.project.warehouse.controller;



import com.project.warehouse.alert.api.AlertController;
import com.project.warehouse.alert.dto.AcknowledgeAlertRequest;
import com.project.warehouse.alert.dto.AlertResponse;
import com.project.warehouse.shared.exception.GlobalExceptionHandler;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.alert.domain.AlertType;
import com.project.warehouse.alert.application.AlertService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AlertController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class AlertControllerWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AlertService alertService;

    @Test
    void getAlerts_shouldUseDefaultServiceMethod() throws Exception {
        when(alertService.getActiveAlerts(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(
                new AlertResponse(1L, 1L, 2L, "B-001", AlertType.EXPIRING_SOON, false, null, null, LocalDateTime.of(2026, 5, 12, 10, 0))
        ), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/api/alerts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].batchNo").value("B-001"))
                .andExpect(jsonPath("$.content[0].alertType").value("EXPIRING_SOON"))
                .andExpect(jsonPath("$.size").value(10));

        verify(alertService).getActiveAlerts(any(Pageable.class));
    }

    @Test
    void getAlerts_shouldFilterByType() throws Exception {
        when(alertService.getActiveAlertsByType(eq(AlertType.EXPIRED), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/api/alerts").param("type", "EXPIRED"))
                .andExpect(status().isOk());

        verify(alertService).getActiveAlertsByType(eq(AlertType.EXPIRED), any(Pageable.class));
    }

    @Test
    void getAlertCountByType_shouldReturnStats() throws Exception {
        when(alertService.getAlertCountByType()).thenReturn(Map.of(
                AlertType.EXPIRED, 2L,
                AlertType.EXPIRING_SOON, 3L
        ));

        mockMvc.perform(get("/api/alerts/stats/count-by-type"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.EXPIRED").value(2))
                .andExpect(jsonPath("$.EXPIRING_SOON").value(3));
    }

    @Test
    void acknowledge_shouldValidateInput() throws Exception {
        AcknowledgeAlertRequest invalid = new AcknowledgeAlertRequest("");

        mockMvc.perform(patch("/api/alerts/1/acknowledge")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void acknowledge_shouldReturn404WhenMissing() throws Exception {
        AcknowledgeAlertRequest request = new AcknowledgeAlertRequest("admin");
        when(alertService.acknowledgeAlert(99L, "admin")).thenThrow(new ResourceNotFoundException("Alert not found: 99"));

        mockMvc.perform(patch("/api/alerts/99/acknowledge")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
