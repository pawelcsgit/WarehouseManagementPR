package com.project.warehouse.delivery.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record CreateDeliveryRequest(
        @Size(max = 60) String deliveryNo,
        @Size(max = 80) String externalDocumentNo,
        Long supplierId,
        @Size(max = 180) String supplierName,
        @Size(max = 32) String supplierTaxId,
        @Size(max = 180) String supplierEmail,
        @Size(max = 40) String supplierPhone,
        LocalDate receivedDate,
        @Size(max = 500) String notes,
        @NotEmpty List<@Valid CreateDeliveryItemRequest> items
) {}
