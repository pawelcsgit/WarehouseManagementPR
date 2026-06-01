package com.project.warehouse.orders.purchase.api;

import com.project.warehouse.orders.purchase.dto.CreatePurchaseOrderRequest;
import com.project.warehouse.orders.purchase.dto.PurchaseOrderResponse;
import com.project.warehouse.orders.purchase.dto.ReceivePurchaseOrderItemRequest;
import com.project.warehouse.orders.purchase.domain.PurchaseOrderStatus;
import com.project.warehouse.orders.purchase.application.PurchaseOrderService;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@PreAuthorize(SecurityExpressions.MANAGER)
@RestController
@RequestMapping("/api/purchase-orders")
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    public PurchaseOrderController(PurchaseOrderService purchaseOrderService) {
        this.purchaseOrderService = purchaseOrderService;
    }

    @PostMapping
    public PurchaseOrderResponse create(@Valid @RequestBody CreatePurchaseOrderRequest request) {
        return purchaseOrderService.create(request);
    }

    @GetMapping
    public Page<PurchaseOrderResponse> getOrders(
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) PurchaseOrderStatus status,
            @ParameterObject @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return purchaseOrderService.getOrders(supplierId, status, pageable);
    }

    @GetMapping("/{id}")
    public PurchaseOrderResponse getById(@PathVariable Long id) {
        return purchaseOrderService.getById(id);
    }

    @PostMapping("/{id}/order")
    public PurchaseOrderResponse markOrdered(@PathVariable Long id) {
        return purchaseOrderService.markOrdered(id);
    }

    @PostMapping("/{id}/items/{itemId}/receive")
    public PurchaseOrderResponse receiveItem(@PathVariable Long id,
                                             @PathVariable Long itemId,
                                             @Valid @RequestBody ReceivePurchaseOrderItemRequest request) {
        return purchaseOrderService.receiveItem(id, itemId, request);
    }

    @PatchMapping("/{id}/cancel")
    public PurchaseOrderResponse cancel(@PathVariable Long id) {
        return purchaseOrderService.cancel(id);
    }
}