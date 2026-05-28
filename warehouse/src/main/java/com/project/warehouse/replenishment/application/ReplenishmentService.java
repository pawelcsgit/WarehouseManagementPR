package com.project.warehouse.replenishment.application;

import com.project.warehouse.orders.purchase.application.PurchaseOrderService;
import com.project.warehouse.orders.purchase.dto.CreatePurchaseOrderItemRequest;
import com.project.warehouse.orders.purchase.dto.CreatePurchaseOrderRequest;
import com.project.warehouse.replenishment.dto.CreateReplenishmentPurchaseOrdersRequest;
import com.project.warehouse.orders.purchase.dto.PurchaseOrderResponse;
import com.project.warehouse.replenishment.dto.ReplenishmentSuggestionResponse;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.stock.domain.BatchStatus;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.catalog.supplier.domain.Supplier;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import com.project.warehouse.catalog.supplier.infrastructure.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ReplenishmentService {

    private static final String FALLBACK_SUPPLIER_NAME = "AUTO_REPLENISHMENT";

    private final ProductRepository productRepository;
    private final StockEntryRepository stockEntryRepository;
    private final SupplierRepository supplierRepository;
    private final PurchaseOrderService purchaseOrderService;

    public ReplenishmentService(ProductRepository productRepository,
                                StockEntryRepository stockEntryRepository,
                                SupplierRepository supplierRepository,
                                PurchaseOrderService purchaseOrderService) {
        this.productRepository = productRepository;
        this.stockEntryRepository = stockEntryRepository;
        this.supplierRepository = supplierRepository;
        this.purchaseOrderService = purchaseOrderService;
    }

    public List<ReplenishmentSuggestionResponse> getSuggestions() {
        List<Product> products = productRepository.findActiveProductsWithMinStockAndCategory();
        List<StockEntry> entries = stockEntryRepository.findAllWithProductAndCategory();

        Map<Long, StockTotals> totalsByProduct = entries.stream()
                .filter(entry -> isAvailableForReplenishment(entry.getStatus()))
                .collect(Collectors.groupingBy(
                        entry -> entry.getProduct().getId(),
                        Collectors.collectingAndThen(Collectors.toList(), this::toStockTotals)
                ));

        Map<Long, StockEntry> latestEntryByProduct = entries.stream()
                .filter(entry -> entry.getProduct() != null && entry.getProduct().getId() != null)
                .collect(Collectors.toMap(
                        entry -> entry.getProduct().getId(),
                        Function.identity(),
                        this::latestEntry
                ));

        return products.stream()
                .map(product -> toSuggestion(product, totalsByProduct.get(product.getId()), latestEntryByProduct.get(product.getId())))
                .filter(suggestion -> suggestion.suggestedQuantity() > 0)
                .toList();
    }

    @Transactional
    public List<PurchaseOrderResponse> createPurchaseOrderDrafts(CreateReplenishmentPurchaseOrdersRequest request) {
        List<ReplenishmentSuggestionResponse> suggestions = filterSuggestions(getSuggestions(), request);
        if (suggestions.isEmpty()) {
            throw new BadRequestException("No replenishment suggestions to create purchase order drafts");
        }

        Supplier forcedSupplier = request != null && request.supplierId() != null
                ? supplierRepository.findById(request.supplierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Supplier not found: " + request.supplierId()))
                : null;

        Map<Long, List<ReplenishmentSuggestionResponse>> suggestionsBySupplier = suggestions.stream()
                .collect(Collectors.groupingBy(
                        suggestion -> forcedSupplier != null
                                ? forcedSupplier.getId()
                                : resolveSupplierId(suggestion),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        return suggestionsBySupplier.entrySet().stream()
                .map(entry -> createDraft(entry.getKey(), entry.getValue(), request))
                .toList();
    }

    private List<ReplenishmentSuggestionResponse> filterSuggestions(List<ReplenishmentSuggestionResponse> suggestions,
                                                                    CreateReplenishmentPurchaseOrdersRequest request) {
        if (request == null || request.productIds() == null || request.productIds().isEmpty()) {
            return suggestions;
        }
        Set<Long> productIds = request.productIds().stream().filter(Objects::nonNull).collect(Collectors.toSet());
        return suggestions.stream()
                .filter(suggestion -> productIds.contains(suggestion.productId()))
                .toList();
    }

    private PurchaseOrderResponse createDraft(Long supplierId,
                                              List<ReplenishmentSuggestionResponse> suggestions,
                                              CreateReplenishmentPurchaseOrdersRequest request) {
        List<CreatePurchaseOrderItemRequest> items = suggestions.stream()
                .map(suggestion -> new CreatePurchaseOrderItemRequest(
                        suggestion.productId(),
                        suggestion.suggestedQuantity(),
                        suggestion.lastPurchasePrice() == null ? BigDecimal.ZERO : suggestion.lastPurchasePrice()
                ))
                .toList();

        return purchaseOrderService.create(new CreatePurchaseOrderRequest(
                supplierId,
                request == null ? null : request.expectedDate(),
                items
        ));
    }

    private Long resolveSupplierId(ReplenishmentSuggestionResponse suggestion) {
        if (suggestion.suggestedSupplierId() != null) {
            return suggestion.suggestedSupplierId();
        }
        return fallbackSupplier().getId();
    }

    private Supplier fallbackSupplier() {
        return supplierRepository.findByNameIgnoreCase(FALLBACK_SUPPLIER_NAME)
                .orElseGet(() -> {
                    Supplier supplier = new Supplier();
                    supplier.setName(FALLBACK_SUPPLIER_NAME);
                    supplier.setActive(true);
                    return supplierRepository.save(supplier);
                });
    }

    private ReplenishmentSuggestionResponse toSuggestion(Product product, StockTotals totals, StockEntry latestEntry) {
        StockTotals safeTotals = totals == null ? new StockTotals(0, 0, 0) : totals;
        int minStockLevel = product.getMinStockLevel() == null ? 0 : product.getMinStockLevel();
        int suggestedQuantity = Math.max(0, minStockLevel - safeTotals.available());
        Supplier supplier = latestEntry == null ? null : latestEntry.getSupplierEntity();

        return new ReplenishmentSuggestionResponse(
                product.getId(),
                product.getName(),
                product.getBarcode(),
                product.getCategory().getCode(),
                product.getCategory().getName(),
                minStockLevel,
                safeTotals.current(),
                safeTotals.reserved(),
                safeTotals.available(),
                suggestedQuantity,
                supplier == null ? null : supplier.getId(),
                supplier == null ? null : supplier.getName(),
                latestEntry == null ? null : latestEntry.getPurchasePrice()
        );
    }

    private StockTotals toStockTotals(List<StockEntry> entries) {
        int current = entries.stream()
                .map(StockEntry::getQuantityCurrent)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum();
        int reserved = entries.stream()
                .map(StockEntry::getQuantityReserved)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum();
        int available = entries.stream()
                .map(StockEntry::getQuantityAvailable)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum();
        return new StockTotals(current, reserved, available);
    }

    private StockEntry latestEntry(StockEntry left, StockEntry right) {
        return Comparator
                .comparing(StockEntry::getReceivedDate, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(StockEntry::getId, Comparator.nullsLast(Comparator.naturalOrder()))
                .compare(left, right) >= 0 ? left : right;
    }

    private boolean isAvailableForReplenishment(BatchStatus status) {
        return status == BatchStatus.ACTIVE || status == BatchStatus.RESERVED;
    }

    private record StockTotals(int current, int reserved, int available) {}
}