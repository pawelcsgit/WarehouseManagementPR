package com.project.warehouse.catalog.category.infrastructure;

import com.project.warehouse.catalog.category.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findByCode(String code);
    boolean existsByNameIgnoreCase(String name);
}
