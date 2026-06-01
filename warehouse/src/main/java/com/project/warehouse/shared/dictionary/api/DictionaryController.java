package com.project.warehouse.shared.dictionary.api;

import com.project.warehouse.shared.dictionary.dto.DictionaryItemResponse;
import com.project.warehouse.shared.dictionary.application.DictionaryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@PreAuthorize(SecurityExpressions.AUTHENTICATED)
@RestController
@RequestMapping("/api/dictionaries")
public class DictionaryController {

    private final DictionaryService dictionaryService;

    public DictionaryController(DictionaryService dictionaryService) {
        this.dictionaryService = dictionaryService;
    }

    @GetMapping("/units")
    public List<DictionaryItemResponse> units() {
        return dictionaryService.getUnits();
    }

    @GetMapping("/alert-types")
    public List<DictionaryItemResponse> alertTypes() {
        return dictionaryService.getAlertTypes();
    }

    @GetMapping("/movement-types")
    public List<DictionaryItemResponse> movementTypes() {
        return dictionaryService.getMovementTypes();
    }

    @GetMapping("/customer-order-statuses")
    public List<DictionaryItemResponse> customerOrderStatuses() {
        return dictionaryService.getCustomerOrderStatuses();
    }

    @GetMapping("/purchase-order-statuses")
    public List<DictionaryItemResponse> purchaseOrderStatuses() {
        return dictionaryService.getPurchaseOrderStatuses();
    }

    @GetMapping("/inventory-count-statuses")
    public List<DictionaryItemResponse> inventoryCountStatuses() {
        return dictionaryService.getInventoryCountStatuses();
    }

    @GetMapping("/batch-statuses")
    public List<DictionaryItemResponse> batchStatuses() {
        return dictionaryService.getBatchStatuses();
    }

    @GetMapping("/customer-return-qualities")
    public List<DictionaryItemResponse> customerReturnQualities() {
        return dictionaryService.getCustomerReturnQualities();
    }

    @GetMapping("/invoice-statuses")
    public List<DictionaryItemResponse> invoiceStatuses() {
        return dictionaryService.getInvoiceStatuses();
    }

    @GetMapping("/payment-methods")
    public List<DictionaryItemResponse> paymentMethods() {
        return dictionaryService.getPaymentMethods();
    }

    @GetMapping("/quality-inspection-statuses")
    public List<DictionaryItemResponse> qualityInspectionStatuses() {
        return dictionaryService.getQualityInspectionStatuses();
    }

    @GetMapping("/warehouse-document-types")
    public List<DictionaryItemResponse> warehouseDocumentTypes() {
        return dictionaryService.getWarehouseDocumentTypes();
    }

    @GetMapping("/warehouse-document-statuses")
    public List<DictionaryItemResponse> warehouseDocumentStatuses() {
        return dictionaryService.getWarehouseDocumentStatuses();
    }

    @GetMapping("/warehouse-location-types")
    public List<DictionaryItemResponse> warehouseLocationTypes() {
        return dictionaryService.getWarehouseLocationTypes();
    }

    @GetMapping("/putaway-task-statuses")
    public List<DictionaryItemResponse> putawayTaskStatuses() {
        return dictionaryService.getPutawayTaskStatuses();
    }

    @GetMapping("/pick-task-statuses")
    public List<DictionaryItemResponse> pickTaskStatuses() {
        return dictionaryService.getPickTaskStatuses();
    }
}