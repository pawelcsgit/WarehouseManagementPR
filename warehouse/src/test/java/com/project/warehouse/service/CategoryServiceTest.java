package com.project.warehouse.service;

import com.project.warehouse.catalog.category.application.CategoryService;
import com.project.warehouse.catalog.category.dto.CategoryResponse;
import com.project.warehouse.catalog.category.dto.CreateCategoryRequest;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.catalog.category.domain.Category;
import com.project.warehouse.catalog.category.infrastructure.CategoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void getAll_shouldReturnSortedCategories() {
        Category b = category(2L, "Warzywa", "WAR");
        Category a = category(1L, "Nabial", "NAB");
        Pageable pageable = PageRequest.of(0, 10);
        when(categoryRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(a, b)));

        Page<CategoryResponse> result = categoryService.getAll(pageable);

        assertEquals(2, result.getTotalElements());
        assertEquals("Nabial", result.getContent().get(0).name());
        assertEquals("Warzywa", result.getContent().get(1).name());
    }

    @Test
    void getById_shouldThrowWhenNotFound() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(
                ResourceNotFoundException.class,
                () -> categoryService.getById(99L)
        );

        assertTrue(ex.getMessage().contains("99"));
    }

    @Test
    void create_shouldThrowWhenNameExists() {
        CreateCategoryRequest request = new CreateCategoryRequest("Nabial", "NAB");
        when(categoryRepository.existsByNameIgnoreCase("Nabial")).thenReturn(true);

        assertThrows(ConflictException.class, () -> categoryService.create(request));
        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void create_shouldSaveAndReturnResponse() {
        CreateCategoryRequest request = new CreateCategoryRequest("Nabial", "NAB");
        when(categoryRepository.existsByNameIgnoreCase("Nabial")).thenReturn(false);
        when(categoryRepository.findByCode("NAB")).thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category toSave = invocation.getArgument(0);
            toSave.setId(10L);
            toSave.setCreatedAt(LocalDateTime.of(2026, 5, 11, 12, 0));
            return toSave;
        });

        CategoryResponse result = categoryService.create(request);

        assertEquals(10L, result.id());
        assertEquals("Nabial", result.name());
        assertEquals("NAB", result.code());
    }

    private Category category(Long id, String name, String code) {
        Category c = new Category();
        c.setId(id);
        c.setName(name);
        c.setCode(code);
        c.setCreatedAt(LocalDateTime.now());
        return c;
    }
}
