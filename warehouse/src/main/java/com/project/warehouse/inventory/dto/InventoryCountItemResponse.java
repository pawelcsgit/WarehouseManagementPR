package com.project.warehouse.inventory.dto;

public record InventoryCountItemResponse(Long id, Long stockEntryId, String productName, String batchNo, Integer systemQuantity, Integer countedQuantity, Integer difference) {}