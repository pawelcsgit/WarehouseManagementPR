package com.project.warehouse.controller;

import com.project.warehouse.admin.time.api.AdminTimeController;
import tools.jackson.databind.ObjectMapper;
import com.project.warehouse.admin.time.dto.TimeOverrideRequest;
import com.project.warehouse.admin.time.dto.TimeStatusResponse;
import com.project.warehouse.shared.exception.GlobalExceptionHandler;
import com.project.warehouse.admin.time.application.TimeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;


import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminTimeController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class AdminTimeControllerWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TimeService timeService;

    @Test
    void getStatus_shouldReturnCurrentEffectiveTime() throws Exception {
        when(timeService.getStatus()).thenReturn(new TimeStatusResponse(
                LocalDateTime.of(2026, 5, 12, 15, 0),
                LocalDate.of(2026, 5, 12),
                false,
                "SYSTEM",
                "Europe/Warsaw"
        ));

        mockMvc.perform(get("/api/admin/time"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("SYSTEM"))
                .andExpect(jsonPath("$.zoneId").value("Europe/Warsaw"))
                .andExpect(jsonPath("$.today").value("2026-05-12"));
    }

    @Test
    void override_shouldAcceptDate() throws Exception {
        TimeOverrideRequest request = new TimeOverrideRequest(LocalDate.of(2026, 5, 20), null);
        when(timeService.getStatus()).thenReturn(new TimeStatusResponse(
                LocalDateTime.of(2026, 5, 20, 0, 0),
                LocalDate.of(2026, 5, 20),
                true,
                "OVERRIDE",
                "Europe/Warsaw"
        ));

        mockMvc.perform(post("/api/admin/time/override")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("OVERRIDE"))
                .andExpect(jsonPath("$.today").value("2026-05-20"));

        verify(timeService).setOverride(LocalDate.of(2026, 5, 20));
    }

    @Test
    void override_shouldRejectWhenBothDateAndDateTimeMissing() throws Exception {
        TimeOverrideRequest request = new TimeOverrideRequest(null, null);

        mockMvc.perform(post("/api/admin/time/override")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void clearOverride_shouldReturnSystemTimeStatus() throws Exception {
        when(timeService.getStatus()).thenReturn(new TimeStatusResponse(
                LocalDateTime.of(2026, 5, 12, 16, 0),
                LocalDate.of(2026, 5, 12),
                false,
                "SYSTEM",
                "Europe/Warsaw"
        ));

        mockMvc.perform(delete("/api/admin/time/override"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overrideActive").value(false))
                .andExpect(jsonPath("$.source").value("SYSTEM"));

        verify(timeService).clearOverride();
    }
}
