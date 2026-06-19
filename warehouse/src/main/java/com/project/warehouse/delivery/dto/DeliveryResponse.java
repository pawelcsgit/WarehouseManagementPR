package com.project.warehouse.delivery.dto;

import com.project.warehouse.delivery.domain.DeliveryStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record DeliveryResponse(
        Long id,
        String deliveryNo,
        String externalDocumentNo,
        Long supplierId,
        String supplierName,
        String supplierTaxId,
        String supplierEmail,
        String supplierPhone,
        LocalDate receivedDate,
        DeliveryStatus status,
        String notes,
        List<DeliveryItemResponse> items,
        LocalDateTime createdAt
) {}
