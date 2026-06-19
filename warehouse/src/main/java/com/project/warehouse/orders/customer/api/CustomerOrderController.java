package com.project.warehouse.orders.customer.api;

import com.project.warehouse.orders.customer.dto.CreateCustomerOrderRequest;
import com.project.warehouse.orders.customer.dto.CustomerOrderResponse;
import com.project.warehouse.orders.customer.application.CustomerOrderService;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/orders")
public class CustomerOrderController {

    private final CustomerOrderService orderService;

    public CustomerOrderController(CustomerOrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @PreAuthorize(SecurityExpressions.AUTHENTICATED)
    public CustomerOrderResponse create(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateCustomerOrderRequest request) {
        return orderService.create(request, idempotencyKey);
    }

    @GetMapping
    @PreAuthorize(SecurityExpressions.SPECIALIST)
    public Page<CustomerOrderResponse> getOrders(
            @ParameterObject
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return orderService.getOrders(pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityExpressions.SPECIALIST)
    public CustomerOrderResponse getById(@PathVariable Long id) {
        return orderService.getById(id);
    }

    @PostMapping("/{id}/reserve")
    @PreAuthorize(SecurityExpressions.SPECIALIST)
    public CustomerOrderResponse reserve(@PathVariable Long id) {
        return orderService.reserve(id);
    }

    @PostMapping("/{id}/pickup")
    @PreAuthorize(SecurityExpressions.SPECIALIST)
    public CustomerOrderResponse pickup(@PathVariable Long id) {
        return orderService.pickup(id);
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize(SecurityExpressions.SPECIALIST)
    public CustomerOrderResponse cancel(@PathVariable Long id) {
        return orderService.cancel(id);
    }
}
