package com.project.warehouse.controller;

import com.project.warehouse.documents.api.WarehouseDocumentController;
import tools.jackson.databind.ObjectMapper;
import com.project.warehouse.documents.dto.CreateWarehouseDocumentItemRequest;
import com.project.warehouse.documents.dto.CreateWarehouseDocumentRequest;
import com.project.warehouse.documents.dto.WarehouseDocumentItemResponse;
import com.project.warehouse.documents.dto.WarehouseDocumentResponse;
import com.project.warehouse.shared.exception.GlobalExceptionHandler;
import com.project.warehouse.documents.domain.WarehouseDocumentStatus;
import com.project.warehouse.documents.domain.WarehouseDocumentType;
import com.project.warehouse.documents.application.WarehouseDocumentService;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = WarehouseDocumentController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class WarehouseDocumentControllerWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private WarehouseDocumentService warehouseDocumentService;

    @Test
    void create_shouldValidateInput() throws Exception {
        CreateWarehouseDocumentRequest invalid = new CreateWarehouseDocumentRequest(
                null,
                "Dostawca",
                null,
                null,
                null,
                List.of()
        );

        mockMvc.perform(post("/api/warehouse-documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void create_shouldReturnDocument() throws Exception {
        CreateWarehouseDocumentRequest request = new CreateWarehouseDocumentRequest(
                WarehouseDocumentType.PZ,
                "Dostawca",
                null,
                10L,
                "dostawa",
                List.of(new CreateWarehouseDocumentItemRequest(
                        null,
                        "5900000000001",
                        null,
                        "B-1",
                        10,
                        LocalDate.of(2026, 6, 1),
                        new BigDecimal("3.50"),
                        null,
                        null
                ))
        );
        when(warehouseDocumentService.create(request)).thenReturn(response(WarehouseDocumentStatus.DRAFT));

        mockMvc.perform(post("/api/warehouse-documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentNo").value("PZ-20260512120000"))
                .andExpect(jsonPath("$.items[0].batchNo").value("B-1"));
    }

    @Test
    void getDocuments_shouldPassFiltersAndReturnPage() throws Exception {
        when(warehouseDocumentService.getDocuments(eq(WarehouseDocumentType.PZ), eq(WarehouseDocumentStatus.DRAFT), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(response(WarehouseDocumentStatus.DRAFT)), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/api/warehouse-documents")
                        .param("type", "PZ")
                        .param("status", "DRAFT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].type").value("PZ"))
                .andExpect(jsonPath("$.content[0].status").value("DRAFT"));
    }

    @Test
    void getById_shouldReturnDocument() throws Exception {
        when(warehouseDocumentService.getById(1L)).thenReturn(response(WarehouseDocumentStatus.DRAFT));

        mockMvc.perform(get("/api/warehouse-documents/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.documentNo").value("PZ-20260512120000"));
    }
    @Test
    void complete_shouldReturnCompletedDocument() throws Exception {
        when(warehouseDocumentService.complete(1L)).thenReturn(response(WarehouseDocumentStatus.COMPLETED));

        mockMvc.perform(post("/api/warehouse-documents/1/complete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void cancel_shouldReturnCancelledDocument() throws Exception {
        when(warehouseDocumentService.cancel(1L)).thenReturn(response(WarehouseDocumentStatus.CANCELLED));

        mockMvc.perform(patch("/api/warehouse-documents/1/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void pdf_shouldReturnPdfBytes() throws Exception {
        when(warehouseDocumentService.generatePdf(1L)).thenReturn("%PDF-1.4".getBytes());

        mockMvc.perform(get("/api/warehouse-documents/1/pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", "attachment; filename=warehouse-document-1.pdf"));
    }

    private WarehouseDocumentResponse response(WarehouseDocumentStatus status) {
        return new WarehouseDocumentResponse(
                1L,
                "PZ-20260512120000",
                WarehouseDocumentType.PZ,
                status,
                LocalDateTime.of(2026, 5, 12, 12, 0),
                status == WarehouseDocumentStatus.COMPLETED ? LocalDateTime.of(2026, 5, 12, 12, 30) : null,
                "Dostawca",
                null,
                null,
                10L,
                "A-01-01",
                "dostawa",
                List.of(new WarehouseDocumentItemResponse(
                        10L,
                        1L,
                        "Mleko",
                        "5900000000001",
                        null,
                        "B-1",
                        10,
                        LocalDate.of(2026, 6, 1),
                        new BigDecimal("3.50"),
                        null,
                        null,
                        10L,
                        "A-01-01"
                )),
                LocalDateTime.of(2026, 5, 12, 12, 0)
        );
    }
}