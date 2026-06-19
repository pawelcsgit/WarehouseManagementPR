package com.project.warehouse.controller;

import com.project.warehouse.stock.api.StockController;
import tools.jackson.databind.ObjectMapper;
import com.project.warehouse.stock.dto.DisposeStockEntryRequest;
import com.project.warehouse.stock.dto.IssueStockByBarcodeRequest;
import com.project.warehouse.stock.dto.IssueStockByBatchRequest;
import com.project.warehouse.stock.dto.IssueStockRequest;
import com.project.warehouse.stock.dto.IssueStockResponse;
import com.project.warehouse.stock.dto.ReceiveStockByBarcodeRequest;
import com.project.warehouse.stock.dto.ReceiveStockRequest;
import com.project.warehouse.stock.dto.StockEntryResponse;
import com.project.warehouse.stock.dto.StockMovementResponse;
import com.project.warehouse.shared.exception.GlobalExceptionHandler;
import com.project.warehouse.shared.exception.InsufficientStockException;
import com.project.warehouse.stock.domain.BatchStatus;
import com.project.warehouse.stock.domain.MovementType;
import com.project.warehouse.stock.application.StockService;
import com.project.warehouse.stock.application.StockExcelReceiveService;
import com.project.warehouse.stock.application.StockReceiveTemplateService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = StockController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class StockControllerWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private StockService stockService;

    @MockitoBean
    private StockExcelReceiveService stockExcelReceiveService;

    @MockitoBean
    private StockReceiveTemplateService stockReceiveTemplateService;

    @Test
    void receive_shouldValidateInput() throws Exception {
        ReceiveStockRequest invalid = new ReceiveStockRequest(1L, "B-1", 0, LocalDate.now().plusDays(2), LocalDate.now(), "SUP", new BigDecimal("3.50"));

        mockMvc.perform(post("/api/stock/receive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void receive_shouldReturnOk() throws Exception {
        ReceiveStockRequest request = new ReceiveStockRequest(1L, "B-1", 10, LocalDate.now().plusDays(2), LocalDate.now(), "SUP", new BigDecimal("3.50"));
        StockEntryResponse response = new StockEntryResponse(1L, 1L, "Mleko", "B-1", 10, 10, 0, 10, request.expiryDate(), request.receivedDate(), "SUP", null, null, null, null, BatchStatus.ACTIVE, new BigDecimal("3.50"), LocalDateTime.of(2026, 5, 12, 12, 0));
        when(stockService.receive(request)).thenReturn(response);

        mockMvc.perform(post("/api/stock/receive")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.quantityCurrent").value(10));
    }

    @Test
    void receiveByBarcode_shouldReturnOk() throws Exception {
        ReceiveStockByBarcodeRequest request = new ReceiveStockByBarcodeRequest("5900000000001", "B-1", 10, LocalDate.now().plusDays(2), LocalDate.now(), "SUP", new BigDecimal("3.50"));
        StockEntryResponse response = new StockEntryResponse(1L, 1L, "Mleko", "B-1", 10, 10, 0, 10, request.expiryDate(), request.receivedDate(), "SUP", null, null, null, null, BatchStatus.ACTIVE, new BigDecimal("3.50"), LocalDateTime.of(2026, 5, 12, 12, 0));
        when(stockService.receiveByBarcode(request)).thenReturn(response);

        mockMvc.perform(post("/api/stock/receive/by-barcode")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productName").value("Mleko"));
    }

    @Test
    void issue_shouldReturnBadRequestWhenInsufficientStock() throws Exception {
        IssueStockRequest request = new IssueStockRequest(1L, 100, "ORDER");
        when(stockService.issue(request, "issue-key-1")).thenThrow(new InsufficientStockException("Insufficient stock"));

        mockMvc.perform(post("/api/stock/issue")
                        .header("Idempotency-Key", "issue-key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void issue_shouldReturnOk() throws Exception {
        IssueStockRequest request = new IssueStockRequest(1L, 4, "ORDER");
        IssueStockResponse response = new IssueStockResponse("op-1", 1L, 4, 4, 6);
        when(stockService.issue(request, "issue-key-2")).thenReturn(response);

        mockMvc.perform(post("/api/stock/issue")
                        .header("Idempotency-Key", "issue-key-2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operationId").value("op-1"))
                .andExpect(jsonPath("$.remainingQuantity").value(6));
    }

    @Test
    void issueByBarcode_shouldReturnOk() throws Exception {
        IssueStockByBarcodeRequest request = new IssueStockByBarcodeRequest("5900000000001", 4, "SCAN");
        IssueStockResponse response = new IssueStockResponse("op-2", 1L, 4, 4, 6);
        when(stockService.issueByBarcode(request, "barcode-key")).thenReturn(response);

        mockMvc.perform(post("/api/stock/issue/by-barcode")
                        .header("Idempotency-Key", "barcode-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operationId").value("op-2"));
    }

    @Test
    void issueByBatch_shouldReturnOk() throws Exception {
        IssueStockByBatchRequest request = new IssueStockByBatchRequest("5900000000001", "B-1", 4, "SCAN");
        IssueStockResponse response = new IssueStockResponse("op-3", 1L, 4, 4, 6);
        when(stockService.issueByBatch(request, "batch-key")).thenReturn(response);

        mockMvc.perform(post("/api/stock/issue/by-batch")
                        .header("Idempotency-Key", "batch-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operationId").value("op-3"))
                .andExpect(jsonPath("$.remainingQuantity").value(6));
    }

    @Test
    void deleteEntry_shouldReturnOk() throws Exception {
        mockMvc.perform(delete("/api/stock/entries/15"))
                .andExpect(status().isOk());
    }

    @Test
    void disposeEntry_shouldReturnMovement() throws Exception {
        DisposeStockEntryRequest request = new DisposeStockEntryRequest("expired");
        StockMovementResponse response = new StockMovementResponse(1L, 1L, 15L, MovementType.DISPOSAL, 6, LocalDateTime.of(2026, 5, 12, 12, 0), "DISPOSAL:expired", "op-1");
        when(stockService.disposeEntry(15L, request)).thenReturn(response);

        mockMvc.perform(post("/api/stock/entries/15/dispose")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movementType").value("DISPOSAL"))
                .andExpect(jsonPath("$.reason").value("DISPOSAL:expired"));
    }

    @Test
    void getMovements_shouldPassFilters() throws Exception {
        when(stockService.searchMovements(
                eq(1L),
                eq(15L),
                eq(MovementType.OUT),
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                eq("ORDER"),
                any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of(
                new StockMovementResponse(1L, 1L, 15L, MovementType.OUT, 2, LocalDateTime.of(2026, 5, 12, 12, 0), "ORDER:ORD-1", "op-1")
        ), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/api/stock/movements")
                        .param("productId", "1")
                        .param("stockEntryId", "15")
                        .param("movementType", "OUT")
                        .param("movedFrom", "2026-05-01T00:00:00")
                        .param("movedTo", "2026-05-31T23:59:00")
                        .param("reason", "ORDER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].movementType").value("OUT"))
                .andExpect(jsonPath("$.content[0].reason").value("ORDER:ORD-1"));
    }
}
