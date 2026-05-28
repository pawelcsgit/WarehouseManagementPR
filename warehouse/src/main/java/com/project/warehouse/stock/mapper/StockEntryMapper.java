package com.project.warehouse.stock.mapper;

import com.project.warehouse.stock.dto.ReceiveStockRequest;
import com.project.warehouse.stock.dto.StockEntryResponse;
import com.project.warehouse.stock.domain.BatchStatus;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.stock.domain.StockEntry;

public final class StockEntryMapper {

    private StockEntryMapper() {
    }

    public static StockEntry toEntity(ReceiveStockRequest request, Product product) {
        StockEntry entry = new StockEntry();
        entry.setProduct(product);
        entry.setBatchNo(request.batchNo());
        entry.setQuantityInitial(request.quantity());
        entry.setQuantityCurrent(request.quantity());
        entry.setQuantityReserved(0);
        entry.setExpiryDate(request.expiryDate());
        entry.setReceivedDate(request.receivedDate());
        entry.setSupplier(request.supplier());
        entry.setStatus(BatchStatus.ACTIVE);
        entry.setPurchasePrice(request.purchasePrice());
        return entry;
    }

    public static StockEntryResponse toResponse(StockEntry entry) {
        Long productId = entry.getProduct() != null ? entry.getProduct().getId() : null;
        String productName = entry.getProduct() != null ? entry.getProduct().getName() : null;
        Long supplierId = entry.getSupplierEntity() != null ? entry.getSupplierEntity().getId() : null;
        String supplierName = entry.getSupplierEntity() != null ? entry.getSupplierEntity().getName() : entry.getSupplier();
        Long locationId = entry.getLocation() != null ? entry.getLocation().getId() : null;
        String locationCode = entry.getLocation() != null ? entry.getLocation().getCode() : null;

        return new StockEntryResponse(
                entry.getId(),
                productId,
                productName,
                entry.getBatchNo(),
                entry.getQuantityInitial(),
                entry.getQuantityCurrent(),
                (entry.getQuantityReserved() == null ? 0 : entry.getQuantityReserved()),
                entry.getQuantityAvailable(),
                entry.getExpiryDate(),
                entry.getReceivedDate(),
                entry.getSupplier(),
                supplierId,
                supplierName,
                locationId,
                locationCode,
                entry.getStatus(),
                entry.getPurchasePrice(),
                entry.getCreatedAt()
        );
    }
}