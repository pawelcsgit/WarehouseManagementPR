package com.project.warehouse.controller;

import com.project.warehouse.catalog.category.api.CategoryController;
import tools.jackson.databind.ObjectMapper;
import com.project.warehouse.catalog.category.dto.CategoryResponse;
import com.project.warehouse.catalog.category.dto.CreateCategoryRequest;
import com.project.warehouse.shared.exception.GlobalExceptionHandler;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.catalog.category.application.CategoryService;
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


import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CategoryController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class CategoryControllerWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CategoryService categoryService;

    @Test
    void getAll_shouldReturnOk() throws Exception {
        when(categoryService.getAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(
                new CategoryResponse(1L, "Nabial", "NAB", LocalDateTime.of(2026, 5, 12, 9, 0))
        ), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Nabial"))
                .andExpect(jsonPath("$.size").value(10));
    }

    @Test
    void getById_shouldReturn404WhenMissing() throws Exception {
        when(categoryService.getById(99L)).thenThrow(new ResourceNotFoundException("Category not found: 99"));

        mockMvc.perform(get("/api/categories/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void create_shouldValidateInput() throws Exception {
        CreateCategoryRequest invalid = new CreateCategoryRequest("", "NAB");

        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void create_shouldReturnCreated() throws Exception {
        CreateCategoryRequest request = new CreateCategoryRequest("Nabial", "NAB");
        CategoryResponse response = new CategoryResponse(1L, "Nabial", "NAB", LocalDateTime.of(2026, 5, 12, 9, 0));
        when(categoryService.create(request)).thenReturn(response);

        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.code").value("NAB"));
    }
}
