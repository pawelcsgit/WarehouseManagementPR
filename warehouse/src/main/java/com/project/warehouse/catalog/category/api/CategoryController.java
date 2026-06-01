package com.project.warehouse.catalog.category.api;

import com.project.warehouse.catalog.category.dto.CategoryResponse;
import com.project.warehouse.catalog.category.dto.CreateCategoryRequest;
import com.project.warehouse.catalog.category.application.CategoryService;
import org.springdoc.core.annotations.ParameterObject;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    @PreAuthorize(SecurityExpressions.AUTHENTICATED)
    public Page<CategoryResponse> getAll(@ParameterObject @PageableDefault(size = 10, sort = "name") Pageable pageable) {
        return categoryService.getAll(pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityExpressions.AUTHENTICATED)
    public CategoryResponse getById(@PathVariable Long id) {
        return categoryService.getById(id);
    }

    @PostMapping
    @PreAuthorize(SecurityExpressions.MANAGER)
    public ResponseEntity<CategoryResponse> create(@Valid @RequestBody CreateCategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.create(request));
    }
}
