package com.project.warehouse.shared.dictionary.application;

import com.project.warehouse.shared.dictionary.dto.DictionaryItemResponse;
import com.project.warehouse.alert.domain.AlertType;
import com.project.warehouse.stock.domain.BatchStatus;
import com.project.warehouse.orders.customer.domain.CustomerOrderStatus;
import com.project.warehouse.returns.domain.CustomerReturnQuality;
import com.project.warehouse.inventory.domain.InventoryCountStatus;
import com.project.warehouse.invoices.domain.InvoiceStatus;
import com.project.warehouse.stock.domain.MovementType;
import com.project.warehouse.invoices.domain.PaymentMethod;
import com.project.warehouse.tasks.picking.domain.PickTaskStatus;
import com.project.warehouse.tasks.putaway.domain.PutawayTaskStatus;
import com.project.warehouse.orders.purchase.domain.PurchaseOrderStatus;
import com.project.warehouse.quality.domain.QualityInspectionStatus;
import com.project.warehouse.catalog.product.domain.UnitType;
import com.project.warehouse.documents.domain.WarehouseDocumentStatus;
import com.project.warehouse.documents.domain.WarehouseDocumentType;
import com.project.warehouse.location.domain.WarehouseLocationType;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Service
public class DictionaryService {

    public List<DictionaryItemResponse> getUnits() {
        return Arrays.stream(UnitType.values())
                .map(type -> new DictionaryItemResponse(type.name(), unitLabel(type)))
                .toList();
    }

    public List<DictionaryItemResponse> getAlertTypes() {
        return Arrays.stream(AlertType.values())
                .map(type -> new DictionaryItemResponse(type.name(), alertTypeLabel(type)))
                .toList();
    }

    public List<DictionaryItemResponse> getMovementTypes() {
        return Arrays.stream(MovementType.values())
                .map(type -> new DictionaryItemResponse(type.name(), movementTypeLabel(type)))
                .toList();
    }

    public List<DictionaryItemResponse> getCustomerOrderStatuses() {
        return Arrays.stream(CustomerOrderStatus.values())
                .map(status -> new DictionaryItemResponse(status.name(), customerOrderStatusLabel(status)))
                .toList();
    }

    public List<DictionaryItemResponse> getPurchaseOrderStatuses() {
        return Arrays.stream(PurchaseOrderStatus.values())
                .map(status -> new DictionaryItemResponse(status.name(), purchaseOrderStatusLabel(status)))
                .toList();
    }

    public List<DictionaryItemResponse> getInventoryCountStatuses() {
        return Arrays.stream(InventoryCountStatus.values())
                .map(status -> new DictionaryItemResponse(status.name(), inventoryCountStatusLabel(status)))
                .toList();
    }

    public List<DictionaryItemResponse> getBatchStatuses() {
        return Arrays.stream(BatchStatus.values())
                .map(status -> new DictionaryItemResponse(status.name(), batchStatusLabel(status)))
                .toList();
    }

    public List<DictionaryItemResponse> getCustomerReturnQualities() {
        return Arrays.stream(CustomerReturnQuality.values())
                .map(status -> new DictionaryItemResponse(status.name(), customerReturnQualityLabel(status)))
                .toList();
    }

    public List<DictionaryItemResponse> getInvoiceStatuses() {
        return Arrays.stream(InvoiceStatus.values())
                .map(status -> new DictionaryItemResponse(status.name(), invoiceStatusLabel(status)))
                .toList();
    }

    public List<DictionaryItemResponse> getPaymentMethods() {
        return Arrays.stream(PaymentMethod.values())
                .map(method -> new DictionaryItemResponse(method.name(), paymentMethodLabel(method)))
                .toList();
    }

    public List<DictionaryItemResponse> getQualityInspectionStatuses() {
        return Arrays.stream(QualityInspectionStatus.values())
                .map(status -> new DictionaryItemResponse(status.name(), qualityInspectionStatusLabel(status)))
                .toList();
    }

    public List<DictionaryItemResponse> getWarehouseDocumentTypes() {
        return Arrays.stream(WarehouseDocumentType.values())
                .map(type -> new DictionaryItemResponse(type.name(), warehouseDocumentTypeLabel(type)))
                .toList();
    }

    public List<DictionaryItemResponse> getWarehouseDocumentStatuses() {
        return Arrays.stream(WarehouseDocumentStatus.values())
                .map(status -> new DictionaryItemResponse(status.name(), warehouseDocumentStatusLabel(status)))
                .toList();
    }

    public List<DictionaryItemResponse> getWarehouseLocationTypes() {
        return Arrays.stream(WarehouseLocationType.values())
                .map(type -> new DictionaryItemResponse(type.name(), warehouseLocationTypeLabel(type)))
                .toList();
    }

    public List<DictionaryItemResponse> getPutawayTaskStatuses() {
        return Arrays.stream(PutawayTaskStatus.values())
                .map(status -> new DictionaryItemResponse(status.name(), putawayTaskStatusLabel(status)))
                .toList();
    }

    public List<DictionaryItemResponse> getPickTaskStatuses() {
        return Arrays.stream(PickTaskStatus.values())
                .map(status -> new DictionaryItemResponse(status.name(), pickTaskStatusLabel(status)))
                .toList();
    }

    private String unitLabel(UnitType type) {
        return switch (type) {
            case KG -> "Kilogram";
            case SZT -> "Sztuka";
            case L -> "Litr";
        };
    }

    private String alertTypeLabel(AlertType type) {
        return switch (type) {
            case EXPIRING_SOON -> "Wygasa wkrotce";
            case EXPIRED -> "Przeterminowany";
            case LOW_STOCK -> "Niski stan";
        };
    }

    private String movementTypeLabel(MovementType type) {
        return switch (type) {
            case IN -> "Przyjecie";
            case OUT -> "Wydanie";
            case DISPOSAL -> "Utylizacja";
            case ADJUSTMENT -> "Korekta";
            case RETURN -> "Zwrot";
            case TRANSFER -> "Przeniesienie";
        };
    }

    private String customerOrderStatusLabel(CustomerOrderStatus status) {
        return switch (status) {
            case NEW -> "Nowe";
            case RESERVED -> "Zarezerwowane";
            case READY_FOR_PICKUP -> "Gotowe do odbioru";
            case COMPLETED -> "Zakonczone";
            case CANCELLED -> "Anulowane";
        };
    }

    private String purchaseOrderStatusLabel(PurchaseOrderStatus status) {
        return switch (status) {
            case DRAFT -> "Szkic";
            case ORDERED -> "Zamowione";
            case PARTIALLY_RECEIVED -> "Czesciowo przyjete";
            case RECEIVED -> "Przyjete";
            case CANCELLED -> "Anulowane";
        };
    }

    private String inventoryCountStatusLabel(InventoryCountStatus status) {
        return switch (status) {
            case OPEN -> "Otwarte";
            case COUNTED -> "Policzone";
            case APPROVED -> "Zatwierdzone";
            case CANCELLED -> "Anulowane";
        };
    }

    private String batchStatusLabel(BatchStatus status) {
        return switch (status) {
            case ACTIVE -> "Aktywna";
            case RESERVED -> "Zarezerwowana";
            case EXPIRED -> "Przeterminowana";
            case DISPOSED -> "Zutylizowana";
            case BLOCKED -> "Zablokowana";
            case QUARANTINE -> "Kwarantanna";
        };
    }

    private String customerReturnQualityLabel(CustomerReturnQuality quality) {
        return switch (quality) {
            case OK -> "OK";
            case DAMAGED -> "Uszkodzone";
            case EXPIRED -> "Przeterminowane";
            case QUARANTINE -> "Kwarantanna";
        };
    }

    private String invoiceStatusLabel(InvoiceStatus status) {
        return switch (status) {
            case IMPORTED -> "Zaimportowana";
            case MATCHED -> "Sparowana";
            case APPROVED -> "Zatwierdzona";
            case PARTIALLY_PAID -> "Czesciowo oplacona";
            case PAID -> "Oplacona";
            case REJECTED -> "Odrzucona";
        };
    }

    private String qualityInspectionStatusLabel(QualityInspectionStatus status) {
        return switch (status) {
            case PENDING -> "Oczekuje";
            case APPROVED -> "Zatwierdzona";
            case REJECTED -> "Odrzucona";
            case DISPOSED -> "Zutylizowana";
        };
    }

    private String warehouseDocumentTypeLabel(WarehouseDocumentType type) {
        return switch (type) {
            case PZ -> "Przyjecie zewnetrzne";
            case WZ -> "Wydanie zewnetrzne";
            case MM -> "Przesuniecie magazynowe";
            case RW -> "Rozchod wewnetrzny";
            case PW -> "Przychod wewnetrzny";
        };
    }

    private String warehouseDocumentStatusLabel(WarehouseDocumentStatus status) {
        return switch (status) {
            case DRAFT -> "Szkic";
            case COMPLETED -> "Zakonczony";
            case CANCELLED -> "Anulowany";
        };
    }

    private String warehouseLocationTypeLabel(WarehouseLocationType type) {
        return switch (type) {
            case RECEIVING -> "Przyjecie";
            case PICKING -> "Kompletacja";
            case BULK -> "Zapas";
            case PACKING -> "Pakowanie";
            case SHIPPING -> "Wysylka";
            case QUARANTINE -> "Kwarantanna";
            case DAMAGED -> "Uszkodzone";
            case RETURNS -> "Zwroty";
            case DISPOSAL -> "Utylizacja";
        };
    }

    private String putawayTaskStatusLabel(PutawayTaskStatus status) {
        return switch (status) {
            case OPEN -> "Otwarte";
            case IN_PROGRESS -> "W trakcie";
            case COMPLETED -> "Zakonczone";
            case CANCELLED -> "Anulowane";
        };
    }

    private String pickTaskStatusLabel(PickTaskStatus status) {
        return switch (status) {
            case OPEN -> "Otwarte";
            case IN_PROGRESS -> "W trakcie";
            case PICKED -> "Zebrane";
            case SHORT_PICKED -> "Brak przy kompletacji";
            case CANCELLED -> "Anulowane";
        };
    }

    private String paymentMethodLabel(PaymentMethod method) {
        return switch (method) {
            case BANK_TRANSFER -> "Przelew";
            case CASH -> "Gotowka";
            case CARD -> "Karta";
            case OTHER -> "Inne";
        };
    }
}