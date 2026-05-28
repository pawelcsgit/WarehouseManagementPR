package com.project.warehouse.service;

import com.project.warehouse.orders.purchase.application.PurchaseOrderService;
import com.project.warehouse.orders.purchase.dto.CreatePurchaseOrderRequest;
import com.project.warehouse.replenishment.application.ReplenishmentService;
import com.project.warehouse.replenishment.dto.CreateReplenishmentPurchaseOrdersRequest;
import com.project.warehouse.orders.purchase.dto.PurchaseOrderResponse;
import com.project.warehouse.replenishment.dto.ReplenishmentSuggestionResponse;
import com.project.warehouse.stock.domain.BatchStatus;
import com.project.warehouse.catalog.category.domain.Category;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.orders.purchase.domain.PurchaseOrderStatus;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.catalog.supplier.domain.Supplier;
import com.project.warehouse.catalog.product.domain.UnitType;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import com.project.warehouse.catalog.supplier.infrastructure.SupplierRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReplenishmentServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private StockEntryRepository stockEntryRepository;

    @Mock
    private SupplierRepository supplierRepository;

    @Mock
    private PurchaseOrderService purchaseOrderService;

    @InjectMocks
    private ReplenishmentService replenishmentService;

    @Test
    void getSuggestions_shouldReturnProductsBelowMinStock() {
        Product milk = product(1L, "Mleko", 10);
        Product cheese = product(2L, "Ser", 5);
        Supplier supplier = supplier(7L, "Nabialex");

        StockEntry milkEntry = stockEntry(10L, milk, 6, 2, BatchStatus.ACTIVE, supplier, new BigDecimal("3.20"));
        StockEntry cheeseEntry = stockEntry(11L, cheese, 7, 0, BatchStatus.ACTIVE, supplier, new BigDecimal("12.00"));

        when(productRepository.findActiveProductsWithMinStockAndCategory()).thenReturn(List.of(milk, cheese));
        when(stockEntryRepository.findAllWithProductAndCategory()).thenReturn(List.of(milkEntry, cheeseEntry));

        List<ReplenishmentSuggestionResponse> result = replenishmentService.getSuggestions();

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).productId());
        assertEquals(6, result.get(0).quantityCurrent());
        assertEquals(2, result.get(0).quantityReserved());
        assertEquals(4, result.get(0).quantityAvailable());
        assertEquals(6, result.get(0).suggestedQuantity());
        assertEquals(7L, result.get(0).suggestedSupplierId());
    }

    @Test
    void createPurchaseOrderDrafts_shouldCreateDraftFromSuggestions() {
        Product milk = product(1L, "Mleko", 10);
        Supplier supplier = supplier(7L, "Nabialex");
        StockEntry milkEntry = stockEntry(10L, milk, 3, 1, BatchStatus.ACTIVE, supplier, new BigDecimal("3.20"));

        when(productRepository.findActiveProductsWithMinStockAndCategory()).thenReturn(List.of(milk));
        when(stockEntryRepository.findAllWithProductAndCategory()).thenReturn(List.of(milkEntry));
        when(purchaseOrderService.create(any(CreatePurchaseOrderRequest.class))).thenReturn(new PurchaseOrderResponse(
                100L,
                "PO-1",
                7L,
                "Nabialex",
                PurchaseOrderStatus.DRAFT,
                LocalDate.of(2026, 6, 1),
                List.of(),
                null
        ));

        List<PurchaseOrderResponse> result = replenishmentService.createPurchaseOrderDrafts(
                new CreateReplenishmentPurchaseOrdersRequest(List.of(1L), null, LocalDate.of(2026, 6, 1))
        );

        assertEquals(1, result.size());
        assertEquals("PO-1", result.get(0).orderNo());

        ArgumentCaptor<CreatePurchaseOrderRequest> captor = ArgumentCaptor.forClass(CreatePurchaseOrderRequest.class);
        verify(purchaseOrderService).create(captor.capture());
        assertEquals(7L, captor.getValue().supplierId());
        assertEquals(1, captor.getValue().items().size());
        assertEquals(8, captor.getValue().items().get(0).quantity());
        assertEquals(new BigDecimal("3.20"), captor.getValue().items().get(0).unitPrice());
    }

    @Test
    void createPurchaseOrderDrafts_shouldUseFallbackSupplierWhenProductHasNoSupplier() {
        Product milk = product(1L, "Mleko", 10);
        Supplier fallback = supplier(99L, "AUTO_REPLENISHMENT");
        StockEntry milkEntry = stockEntry(10L, milk, 0, 0, BatchStatus.ACTIVE, null, BigDecimal.ZERO);

        when(productRepository.findActiveProductsWithMinStockAndCategory()).thenReturn(List.of(milk));
        when(stockEntryRepository.findAllWithProductAndCategory()).thenReturn(List.of(milkEntry));
        when(supplierRepository.findByNameIgnoreCase("AUTO_REPLENISHMENT")).thenReturn(Optional.of(fallback));
        when(purchaseOrderService.create(any(CreatePurchaseOrderRequest.class))).thenReturn(new PurchaseOrderResponse(
                100L,
                "PO-1",
                99L,
                "AUTO_REPLENISHMENT",
                PurchaseOrderStatus.DRAFT,
                null,
                List.of(),
                null
        ));

        replenishmentService.createPurchaseOrderDrafts(new CreateReplenishmentPurchaseOrdersRequest(null, null, null));

        ArgumentCaptor<CreatePurchaseOrderRequest> captor = ArgumentCaptor.forClass(CreatePurchaseOrderRequest.class);
        verify(purchaseOrderService).create(captor.capture());
        assertEquals(99L, captor.getValue().supplierId());
        assertEquals(10, captor.getValue().items().get(0).quantity());
    }

    private Product product(Long id, String name, int minStockLevel) {
        Category category = new Category();
        category.setId(1L);
        category.setCode("NAB");
        category.setName("Nabial");

        Product product = new Product();
        product.setId(id);
        product.setName(name);
        product.setBarcode("590" + id);
        product.setCategory(category);
        product.setUnit(UnitType.SZT);
        product.setMinStockLevel(minStockLevel);
        product.setActive(true);
        return product;
    }

    private Supplier supplier(Long id, String name) {
        Supplier supplier = new Supplier();
        supplier.setId(id);
        supplier.setName(name);
        supplier.setActive(true);
        return supplier;
    }

    private StockEntry stockEntry(Long id,
                                  Product product,
                                  int current,
                                  int reserved,
                                  BatchStatus status,
                                  Supplier supplier,
                                  BigDecimal purchasePrice) {
        StockEntry entry = new StockEntry();
        entry.setId(id);
        entry.setProduct(product);
        entry.setBatchNo("B-" + id);
        entry.setQuantityInitial(current);
        entry.setQuantityCurrent(current);
        entry.setQuantityReserved(reserved);
        entry.setStatus(status);
        entry.setSupplierEntity(supplier);
        entry.setReceivedDate(LocalDate.of(2026, 5, 20));
        entry.setExpiryDate(LocalDate.of(2026, 6, 20));
        entry.setPurchasePrice(purchasePrice);
        return entry;
    }
}