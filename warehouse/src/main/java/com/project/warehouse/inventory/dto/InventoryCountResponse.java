package com.project.warehouse.inventory.dto;

import com.project.warehouse.inventory.domain.InventoryCountStatus;
import java.time.LocalDateTime;
import java.util.List;

public record InventoryCountResponse(Long id, String countNo, InventoryCountStatus status, LocalDateTime countedAt, LocalDateTime approvedAt, List<InventoryCountItemResponse> items) {}