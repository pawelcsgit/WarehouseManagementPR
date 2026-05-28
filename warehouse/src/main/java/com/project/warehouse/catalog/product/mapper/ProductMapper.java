package com.project.warehouse.catalog.product.mapper;

import com.project.warehouse.catalog.product.dto.CreateProductRequest;
import com.project.warehouse.catalog.product.dto.ProductResponse;
import com.project.warehouse.catalog.category.domain.Category;
import com.project.warehouse.catalog.product.domain.Product;

public final class ProductMapper {

    private ProductMapper() {
    }

    public static Product toEntity(CreateProductRequest request, Category category) {
        Product product = new Product();
        product.setName(request.name());
        product.setCategory(category);
        product.setUnit(request.unit());
        product.setBarcode(request.barcode());
        product.setMinStockLevel(request.minStockLevel());
        product.setActive(request.active());
        return product;
    }

    public static void updateEntity(Product product, CreateProductRequest request, Category category) {
        product.setName(request.name());
        product.setCategory(category);
        product.setUnit(request.unit());
        product.setBarcode(request.barcode());
        product.setMinStockLevel(request.minStockLevel());
        product.setActive(request.active());
    }

    public static ProductResponse toResponse(Product product) {
        return toResponse(product, 0, 0, 0);
    }

    public static ProductResponse toResponse(Product product,
                                             int quantityCurrent,
                                             int quantityReserved,
                                             int quantityAvailable) {
        Long categoryId = product.getCategory() != null ? product.getCategory().getId() : null;
        String categoryName = product.getCategory() != null ? product.getCategory().getName() : null;

        return new ProductResponse(
                product.getId(),
                product.getName(),
                categoryId,
                categoryName,
                product.getUnit(),
                product.getBarcode(),
                product.getMinStockLevel(),
                quantityCurrent,
                quantityReserved,
                quantityAvailable,
                product.getActive(),
                product.getCreatedAt()
        );
    }
}
