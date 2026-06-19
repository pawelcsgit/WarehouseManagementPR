package com.project.warehouse.catalog.product.mapper;

import com.project.warehouse.catalog.product.dto.CreateProductRequest;
import com.project.warehouse.catalog.product.dto.ProductResponse;
import com.project.warehouse.catalog.category.domain.Category;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.location.domain.WarehouseLocation;

public final class ProductMapper {

    private ProductMapper() {
    }

    public static Product toEntity(CreateProductRequest request, Category category, WarehouseLocation defaultLocation) {
        Product product = new Product();
        product.setName(request.name());
        product.setCategory(category);
        product.setUnit(request.unit());
        product.setBarcode(request.barcode());
        product.setMinStockLevel(request.minStockLevel());
        product.setActive(request.active());
        product.setDefaultLocation(defaultLocation);
        product.setItemWidthCm(request.itemWidthCm());
        product.setItemLengthCm(request.itemLengthCm());
        return product;
    }

    public static void updateEntity(Product product, CreateProductRequest request, Category category, WarehouseLocation defaultLocation) {
        product.setName(request.name());
        product.setCategory(category);
        product.setUnit(request.unit());
        product.setBarcode(request.barcode());
        product.setMinStockLevel(request.minStockLevel());
        product.setActive(request.active());
        product.setDefaultLocation(defaultLocation);
        product.setItemWidthCm(request.itemWidthCm());
        product.setItemLengthCm(request.itemLengthCm());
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
        Long defaultLocationId = product.getDefaultLocation() != null ? product.getDefaultLocation().getId() : null;
        String defaultLocationCode = product.getDefaultLocation() != null ? product.getDefaultLocation().getCode() : null;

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
                defaultLocationId,
                defaultLocationCode,
                product.getItemWidthCm(),
                product.getItemLengthCm(),
                itemArea(product),
                product.getCreatedAt()
        );
    }

    private static Integer itemArea(Product product) {
        if (product.getItemWidthCm() == null || product.getItemLengthCm() == null) {
            return null;
        }
        return product.getItemWidthCm() * product.getItemLengthCm();
    }
}
