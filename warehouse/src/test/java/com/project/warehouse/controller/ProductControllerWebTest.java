package com.project.warehouse.controller;

import com.project.warehouse.catalog.product.api.ProductController;
import tools.jackson.databind.ObjectMapper;
import com.project.warehouse.catalog.product.dto.CreateProductRequest;
import com.project.warehouse.catalog.product.dto.ProductResponse;
import com.project.warehouse.stock.dto.StockEntryResponse;
import com.project.warehouse.shared.exception.GlobalExceptionHandler;
import com.project.warehouse.stock.domain.BatchStatus;
import com.project.warehouse.catalog.product.domain.UnitType;
import com.project.warehouse.catalog.product.application.ProductService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ProductController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class ProductControllerWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProductService productService;

    @Test
    void getAll_shouldReturnOk() throws Exception {
        when(productService.getAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(
                new ProductResponse(1L, "Mleko", 2L, "Nabial", UnitType.SZT, "5900000000001", 5, 6, 0, 6, true, null, null, null, null, null, LocalDateTime.of(2026, 5, 12, 9, 0))
        ), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Mleko"))
                .andExpect(jsonPath("$.content[0].barcode").value("5900000000001"))
                .andExpect(jsonPath("$.size").value(10));
    }

    @Test
    void create_shouldValidateInput() throws Exception {
        CreateProductRequest invalid = new CreateProductRequest("Mleko", 1L, UnitType.SZT, "", 0, true, null, null, null);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void create_shouldReturnCreated() throws Exception {
        CreateProductRequest request = new CreateProductRequest("Mleko", 2L, UnitType.SZT, "5900000000001", 5, true, null, null, null);
        ProductResponse response = new ProductResponse(1L, "Mleko", 2L, "Nabial", UnitType.SZT, "5900000000001", 5, 6, 0, 6, true, null, null, null, null, null, LocalDateTime.of(2026, 5, 12, 9, 0));
        when(productService.create(request)).thenReturn(response);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.categoryName").value("Nabial"));
    }

    @Test
    void getByBarcode_shouldReturnProduct() throws Exception {
        when(productService.getByBarcode("5900000000001")).thenReturn(
                new ProductResponse(1L, "Mleko", 2L, "Nabial", UnitType.SZT, "5900000000001", 5, 6, 0, 6, true, null, null, null, null, null, LocalDateTime.of(2026, 5, 12, 9, 0))
        );

        mockMvc.perform(get("/api/products/barcode/5900000000001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.barcode").value("5900000000001"));
    }

    @Test
    void getStockByProduct_shouldReturnEntries() throws Exception {
        when(productService.getStockByProduct(eq(1L), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(
                new StockEntryResponse(1L, 1L, "Mleko", "B-1", 10, 6, 0, 6, LocalDate.now().plusDays(3), LocalDate.now(), "SUP", null, null, null, null, BatchStatus.ACTIVE, new BigDecimal("3.50"), LocalDateTime.of(2026, 5, 12, 10, 0))
        ), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/api/products/1/stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].productName").value("Mleko"))
                .andExpect(jsonPath("$.content[0].quantityCurrent").value(6))
                .andExpect(jsonPath("$.size").value(10));
    }
}

