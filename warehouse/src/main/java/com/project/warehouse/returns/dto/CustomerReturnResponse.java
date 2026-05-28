package com.project.warehouse.returns.dto;

import com.project.warehouse.returns.domain.CustomerReturnQuality;
import java.time.LocalDateTime;

public record CustomerReturnResponse(Long id, String returnNo, Long orderId, String orderNo, Long productId, String productName, Long stockEntryId, Integer quantity, CustomerReturnQuality quality, String reason, LocalDateTime returnedAt) {}