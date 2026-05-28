package com.project.warehouse.inventory.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record CreateInventoryCountRequest(@NotEmpty List<Long> stockEntryIds) {}