package com.project.warehouse.replenishment.api;

import com.project.warehouse.replenishment.dto.CreateReplenishmentPurchaseOrdersRequest;
import com.project.warehouse.orders.purchase.dto.PurchaseOrderResponse;
import com.project.warehouse.replenishment.dto.ReplenishmentSuggestionResponse;
import com.project.warehouse.replenishment.application.ReplenishmentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@PreAuthorize(SecurityExpressions.MANAGER)
@RestController
@RequestMapping("/api/replenishment")
public class ReplenishmentController {

    private final ReplenishmentService replenishmentService;

    public ReplenishmentController(ReplenishmentService replenishmentService) {
        this.replenishmentService = replenishmentService;
    }

    @GetMapping("/suggestions")
    public List<ReplenishmentSuggestionResponse> getSuggestions() {
        return replenishmentService.getSuggestions();
    }

    @PostMapping("/purchase-orders")
    public List<PurchaseOrderResponse> createPurchaseOrderDrafts(
            @Valid @RequestBody(required = false) CreateReplenishmentPurchaseOrdersRequest request) {
        return replenishmentService.createPurchaseOrderDrafts(request);
    }
}