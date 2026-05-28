package com.project.warehouse.service;

import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.orders.purchase.application.PurchaseOrderService;
import com.project.warehouse.orders.purchase.dto.CreatePurchaseOrderItemRequest;
import com.project.warehouse.orders.purchase.dto.CreatePurchaseOrderRequest;
import com.project.warehouse.orders.purchase.dto.PurchaseOrderResponse;
import com.project.warehouse.orders.purchase.dto.ReceivePurchaseOrderItemRequest;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.catalog.category.domain.Category;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.orders.purchase.domain.PurchaseOrder;
import com.project.warehouse.orders.purchase.domain.PurchaseOrderItem;
import com.project.warehouse.orders.purchase.domain.PurchaseOrderStatus;
import com.project.warehouse.catalog.supplier.domain.Supplier;
import com.project.warehouse.catalog.product.domain.UnitType;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.orders.purchase.infrastructure.PurchaseOrderRepository;
import com.project.warehouse.catalog.supplier.infrastructure.SupplierRepository;
import com.project.warehouse.stock.application.StockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PurchaseOrderServiceTest {

    @Mock
    private PurchaseOrderRepository orderRepository;

    @Mock
    private SupplierRepository supplierRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private StockService stockService;

    @Mock
    private TimeService timeService;

    @InjectMocks
    private PurchaseOrderService purchaseOrderService;

    @BeforeEach
    void setUp() {
        lenient().when(timeService.nowDateTime()).thenReturn(LocalDateTime.of(2026, 5, 24, 10, 0));
    }

    @Test
    void create_shouldCreateDraftOrderWithItems() {
        Supplier supplier = supplier(1L);
        Product product = product(2L, "Mleko");
        CreatePurchaseOrderRequest request = new CreatePurchaseOrderRequest(
                1L,
                LocalDate.of(2026, 5, 30),
                List.of(new CreatePurchaseOrderItemRequest(2L, 10, new BigDecimal("3.50")))
        );

        when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier));
        when(productRepository.findById(2L)).thenReturn(Optional.of(product));
        when(orderRepository.save(any(PurchaseOrder.class))).thenAnswer(invocation -> {
            PurchaseOrder order = invocation.getArgument(0);
            order.setId(20L);
            order.getItems().get(0).setId(30L);
            return order;
        });

        PurchaseOrderResponse result = purchaseOrderService.create(request);

        assertEquals(20L, result.id());
        assertEquals(PurchaseOrderStatus.DRAFT, result.status());
        assertEquals(1L, result.supplierId());
        assertEquals(1, result.items().size());
        assertEquals(10, result.items().get(0).orderedQuantity());
        assertEquals(0, result.items().get(0).receivedQuantity());
    }

    @Test
    void create_shouldThrowWhenSupplierMissing() {
        CreatePurchaseOrderRequest request = new CreatePurchaseOrderRequest(
                99L,
                null,
                List.of(new CreatePurchaseOrderItemRequest(2L, 10, BigDecimal.ONE))
        );
        when(supplierRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> purchaseOrderService.create(request));
        verify(orderRepository, never()).save(any(PurchaseOrder.class));
    }

    @Test
    void markOrdered_shouldMoveDraftToOrdered() {
        PurchaseOrder order = purchaseOrder(10L, PurchaseOrderStatus.DRAFT, purchaseOrderItem(100L, product(1L, "Mleko"), 10, 0));
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));

        PurchaseOrderResponse result = purchaseOrderService.markOrdered(10L);

        assertEquals(PurchaseOrderStatus.ORDERED, result.status());
    }

    @Test
    void markOrdered_shouldRejectNonDraftOrder() {
        PurchaseOrder order = purchaseOrder(10L, PurchaseOrderStatus.ORDERED, purchaseOrderItem(100L, product(1L, "Mleko"), 10, 0));
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));

        assertThrows(ConflictException.class, () -> purchaseOrderService.markOrdered(10L));
    }

    @Test
    void receiveItem_shouldMarkPartiallyReceived() {
        PurchaseOrderItem item = purchaseOrderItem(100L, product(1L, "Mleko"), 10, 0);
        PurchaseOrder order = purchaseOrder(10L, PurchaseOrderStatus.ORDERED, item);
        ReceivePurchaseOrderItemRequest request = new ReceivePurchaseOrderItemRequest(
                4,
                "B-1",
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 5, 24),
                new BigDecimal("3.50")
        );
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));

        PurchaseOrderResponse result = purchaseOrderService.receiveItem(10L, 100L, request);

        assertEquals(PurchaseOrderStatus.PARTIALLY_RECEIVED, result.status());
        assertEquals(4, result.items().get(0).receivedQuantity());
        verify(stockService).receive(any());
    }

    @Test
    void receiveItem_shouldMarkReceivedWhenAllItemsReceived() {
        PurchaseOrderItem item = purchaseOrderItem(100L, product(1L, "Mleko"), 10, 6);
        PurchaseOrder order = purchaseOrder(10L, PurchaseOrderStatus.PARTIALLY_RECEIVED, item);
        ReceivePurchaseOrderItemRequest request = new ReceivePurchaseOrderItemRequest(
                4,
                "B-2",
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 5, 24),
                new BigDecimal("3.50")
        );
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));

        PurchaseOrderResponse result = purchaseOrderService.receiveItem(10L, 100L, request);

        assertEquals(PurchaseOrderStatus.RECEIVED, result.status());
        assertEquals(10, result.items().get(0).receivedQuantity());
    }

    @Test
    void receiveItem_shouldRejectQuantityGreaterThanOrdered() {
        PurchaseOrderItem item = purchaseOrderItem(100L, product(1L, "Mleko"), 10, 8);
        PurchaseOrder order = purchaseOrder(10L, PurchaseOrderStatus.ORDERED, item);
        ReceivePurchaseOrderItemRequest request = new ReceivePurchaseOrderItemRequest(
                3,
                "B-3",
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 5, 24),
                new BigDecimal("3.50")
        );
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));

        assertThrows(ConflictException.class, () -> purchaseOrderService.receiveItem(10L, 100L, request));
        verify(stockService, never()).receive(any());
    }

    @Test
    void cancel_shouldRejectReceivedOrder() {
        PurchaseOrder order = purchaseOrder(10L, PurchaseOrderStatus.RECEIVED, purchaseOrderItem(100L, product(1L, "Mleko"), 10, 10));
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));

        assertThrows(ConflictException.class, () -> purchaseOrderService.cancel(10L));
    }

    private PurchaseOrder purchaseOrder(Long id, PurchaseOrderStatus status, PurchaseOrderItem item) {
        PurchaseOrder order = new PurchaseOrder();
        order.setId(id);
        order.setOrderNo("PO-1");
        order.setSupplier(supplier(1L));
        order.setStatus(status);
        order.setExpectedDate(LocalDate.of(2026, 5, 30));
        order.addItem(item);
        return order;
    }

    private PurchaseOrderItem purchaseOrderItem(Long id, Product product, int ordered, int received) {
        PurchaseOrderItem item = new PurchaseOrderItem();
        item.setId(id);
        item.setProduct(product);
        item.setOrderedQuantity(ordered);
        item.setReceivedQuantity(received);
        item.setUnitPrice(new BigDecimal("3.50"));
        return item;
    }

    private Supplier supplier(Long id) {
        Supplier supplier = new Supplier();
        supplier.setId(id);
        supplier.setName("Dostawca");
        supplier.setActive(true);
        return supplier;
    }

    private Product product(Long id, String name) {
        Category category = new Category();
        category.setId(1L);
        category.setCode("NAB");
        category.setName("Nabial");

        Product product = new Product();
        product.setId(id);
        product.setName(name);
        product.setCategory(category);
        product.setUnit(UnitType.SZT);
        product.setBarcode("590" + id);
        product.setActive(true);
        return product;
    }
}