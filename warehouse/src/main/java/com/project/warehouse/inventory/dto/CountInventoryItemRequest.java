package com.project.warehouse.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CountInventoryItemRequest(@NotNull @Min(0) Integer countedQuantity) {}