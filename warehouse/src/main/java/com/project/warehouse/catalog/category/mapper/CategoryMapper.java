package com.project.warehouse.catalog.category.mapper;

import com.project.warehouse.catalog.category.dto.CategoryResponse;
import com.project.warehouse.catalog.category.dto.CreateCategoryRequest;
import com.project.warehouse.catalog.category.domain.Category;

public final class CategoryMapper {

    private CategoryMapper() {
    }

    public static Category toEntity(CreateCategoryRequest request) {
        Category category = new Category();
        category.setName(request.name());
        category.setCode(request.code());
        return category;
    }

    public static void updateEntity(Category category, CreateCategoryRequest request) {
        category.setName(request.name());
        category.setCode(request.code());
    }

    public static CategoryResponse toResponse(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getCode(),
                category.getCreatedAt()
        );
    }
}
