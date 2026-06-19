package com.project.warehouse.service;

import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.catalog.category.domain.Category;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.catalog.product.domain.UnitType;
import com.project.warehouse.orders.customer.application.CustomerOrderService;
import com.project.warehouse.orders.customer.domain.*;
import com.project.warehouse.orders.customer.dto.CreateCustomerOrderItemRequest;
import com.project.warehouse.orders.customer.dto.CreateCustomerOrderRequest;
import com.project.warehouse.orders.customer.dto.CustomerOrderResponse;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.InsufficientStockException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.orders.customer.infrastructure.CustomerOrderRepository;
import com.project.warehouse.orders.customer.infrastructure.CustomerOrderReservationRepository;
import com.project.warehouse.orders.customer.infrastructure.CustomerOrderStatusHistoryRepository;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.stock.domain.MovementType;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.stock.domain.StockMovement;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import com.project.warehouse.stock.infrastructure.StockMovementRepository;
import com.project.warehouse.tasks.picking.application.PickTaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
class CustomerOrderServiceTest {

    @Mock
    private CustomerOrderRepository orderRepository;

    @Mock
    private CustomerOrderReservationRepository reservationRepository;

    @Mock
    private CustomerOrderStatusHistoryRepository statusHistoryRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private StockEntryRepository stockEntryRepository;

    @Mock
    private StockMovementRepository stockMovementRepository;

    @Mock
    private TimeService timeService;

    @Mock
    private PickTaskService pickTaskService;

    @InjectMocks
    private CustomerOrderService orderService;

    @BeforeEach
    void setUp() {
        lenient().when(timeService.nowDate()).thenReturn(LocalDate.of(2026, 5, 12));
        lenient().when(timeService.nowDateTime()).thenReturn(LocalDateTime.of(2026, 5, 12, 12, 0));
    }

    @Test
    void create_shouldCreateOrderReserveStockAndCreatePickTask() {
        Product product = product(1L, "Mleko");
        StockEntry entry = stockEntry(1L, product, 10, 0, LocalDate.of(2026, 5, 14));
        CreateCustomerOrderRequest request = new CreateCustomerOrderRequest(
                "Klient A",
                List.of(new CreateCustomerOrderItemRequest(1L, 4))
        );

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(orderRepository.existsByOrderNo(anyString())).thenReturn(false);
        when(orderRepository.save(any(CustomerOrder.class))).thenAnswer(invocation -> {
            CustomerOrder order = invocation.getArgument(0);
            order.setId(10L);
            order.getItems().get(0).setId(100L);
            return order;
        });
        when(stockEntryRepository.findFifoEntriesForUpdate(eq(1L), any(LocalDate.class))).thenReturn(List.of(entry));
        when(reservationRepository.save(any(CustomerOrderReservation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(statusHistoryRepository.findByOrderIdOrderByChangedAtDesc(10L)).thenReturn(List.of());

        CustomerOrderResponse result = orderService.create(request);

        assertEquals(10L, result.id());
        assertEquals("Klient A", result.customerName());
        assertEquals(CustomerOrderStatus.RESERVED, result.status());
        assertEquals(1, result.items().size());
        assertEquals(4, result.items().get(0).requestedQuantity());
        assertEquals(4, entry.getQuantityReserved());
        verify(reservationRepository).save(any(CustomerOrderReservation.class));
        verify(pickTaskService).createForReservation(any(CustomerOrder.class), any(CustomerOrderItem.class), any(CustomerOrderReservation.class));
        verify(statusHistoryRepository, times(2)).save(any(CustomerOrderStatusHistory.class));
    }

    @Test
    void create_shouldThrowWhenProductMissing() {
        CreateCustomerOrderRequest request = new CreateCustomerOrderRequest(
                "Klient A",
                List.of(new CreateCustomerOrderItemRequest(99L, 4))
        );
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> orderService.create(request));
        verify(orderRepository, never()).save(any(CustomerOrder.class));
    }

    @Test
    void reserve_shouldReserveUsingFifoAndMarkReserved() {
        Product product = product(1L, "Mleko");
        CustomerOrder order = order(10L, "ORD-1", CustomerOrderStatus.NEW, orderItem(100L, product, 8));
        StockEntry first = stockEntry(1L, product, 5, 0, LocalDate.of(2026, 5, 14));
        StockEntry second = stockEntry(2L, product, 10, 2, LocalDate.of(2026, 5, 20));

        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
        when(stockEntryRepository.findFifoEntriesForUpdate(eq(1L), any(LocalDate.class))).thenReturn(List.of(first, second));
        when(statusHistoryRepository.findByOrderIdOrderByChangedAtDesc(10L)).thenReturn(List.of());

        CustomerOrderResponse result = orderService.reserve(10L);

        assertEquals(CustomerOrderStatus.RESERVED, result.status());
        assertEquals(5, first.getQuantityReserved());
        assertEquals(5, second.getQuantityReserved());
        assertEquals(8, order.getItems().get(0).getReservedQuantity());
        verify(reservationRepository, times(2)).save(any(CustomerOrderReservation.class));
        verify(statusHistoryRepository).save(any(CustomerOrderStatusHistory.class));
    }

    @Test
    void reserve_shouldThrowWhenAvailableStockIsTooLow() {
        Product product = product(1L, "Mleko");
        CustomerOrder order = order(10L, "ORD-1", CustomerOrderStatus.NEW, orderItem(100L, product, 8));
        StockEntry first = stockEntry(1L, product, 5, 0, LocalDate.of(2026, 5, 14));

        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
        when(stockEntryRepository.findFifoEntriesForUpdate(eq(1L), any(LocalDate.class))).thenReturn(List.of(first));

        assertThrows(InsufficientStockException.class, () -> orderService.reserve(10L));
    }

    @Test
    void reserve_shouldThrowWhenOrderIsNotNew() {
        Product product = product(1L, "Mleko");
        CustomerOrder order = order(10L, "ORD-1", CustomerOrderStatus.COMPLETED, orderItem(100L, product, 2));
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));

        assertThrows(ConflictException.class, () -> orderService.reserve(10L));
        verify(stockEntryRepository, never()).findFifoEntriesForUpdate(anyLong(), any(LocalDate.class));
    }

    @Test
    void pickup_shouldIssueReservedStockAndCreateOrderMovement() {
        Product product = product(1L, "Mleko");
        CustomerOrderItem item = orderItem(100L, product, 8);
        item.setReservedQuantity(8);
        CustomerOrder order = order(10L, "ORD-1", CustomerOrderStatus.READY_FOR_PICKUP, item);
        StockEntry entry = stockEntry(1L, product, 10, 8, LocalDate.of(2026, 5, 14));
        CustomerOrderReservation reservation = reservation(200L, order, item, entry, 8);

        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
        when(reservationRepository.findByOrderIdOrderByIdAsc(10L)).thenReturn(List.of(reservation));
        when(statusHistoryRepository.findByOrderIdOrderByChangedAtDesc(10L)).thenReturn(List.of());

        CustomerOrderResponse result = orderService.pickup(10L);

        assertEquals(CustomerOrderStatus.COMPLETED, result.status());
        assertEquals(2, entry.getQuantityCurrent());
        assertEquals(0, entry.getQuantityReserved());
        assertEquals(8, item.getIssuedQuantity());
        assertEquals(0, item.getReservedQuantity());

        ArgumentCaptor<StockMovement> movementCaptor = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository).save(movementCaptor.capture());
        assertEquals(MovementType.OUT, movementCaptor.getValue().getMovementType());
        assertEquals("ORDER:ORD-1", movementCaptor.getValue().getReason());
        verify(reservationRepository).deleteByOrderId(10L);
    }

    @Test
    void pickup_shouldRejectExpiredReservedStock() {
        Product product = product(1L, "Mleko");
        CustomerOrderItem item = orderItem(100L, product, 8);
        item.setReservedQuantity(8);
        CustomerOrder order = order(10L, "ORD-1", CustomerOrderStatus.READY_FOR_PICKUP, item);
        StockEntry entry = stockEntry(1L, product, 10, 8, LocalDate.of(2026, 5, 1));
        CustomerOrderReservation reservation = reservation(200L, order, item, entry, 8);

        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
        when(reservationRepository.findByOrderIdOrderByIdAsc(10L)).thenReturn(List.of(reservation));

        assertThrows(ConflictException.class, () -> orderService.pickup(10L));

        assertEquals(10, entry.getQuantityCurrent());
        assertEquals(8, entry.getQuantityReserved());
        verify(stockMovementRepository, never()).save(any(StockMovement.class));
        verify(reservationRepository, never()).deleteByOrderId(10L);
    }

    @Test
    void cancel_shouldReleaseReservationsAndMarkCancelled() {
        Product product = product(1L, "Mleko");
        CustomerOrderItem item = orderItem(100L, product, 5);
        item.setReservedQuantity(5);
        CustomerOrder order = order(10L, "ORD-1", CustomerOrderStatus.RESERVED, item);
        StockEntry entry = stockEntry(1L, product, 10, 5, LocalDate.of(2026, 5, 14));
        CustomerOrderReservation reservation = reservation(200L, order, item, entry, 5);

        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
        when(reservationRepository.findByOrderIdOrderByIdAsc(10L)).thenReturn(List.of(reservation));
        when(statusHistoryRepository.findByOrderIdOrderByChangedAtDesc(10L)).thenReturn(List.of());

        CustomerOrderResponse result = orderService.cancel(10L);

        assertEquals(CustomerOrderStatus.CANCELLED, result.status());
        assertEquals(0, entry.getQuantityReserved());
        assertEquals(0, item.getReservedQuantity());
        verify(reservationRepository).deleteByOrderId(10L);
    }

    private CustomerOrder order(Long id, String orderNo, CustomerOrderStatus status, CustomerOrderItem item) {
        CustomerOrder order = new CustomerOrder();
        order.setId(id);
        order.setOrderNo(orderNo);
        order.setCustomerName("Klient A");
        order.setStatus(status);
        order.addItem(item);
        return order;
    }

    private CustomerOrderItem orderItem(Long id, Product product, int requestedQuantity) {
        CustomerOrderItem item = new CustomerOrderItem();
        item.setId(id);
        item.setProduct(product);
        item.setRequestedQuantity(requestedQuantity);
        item.setReservedQuantity(0);
        item.setIssuedQuantity(0);
        return item;
    }

    private CustomerOrderReservation reservation(Long id,
                                                 CustomerOrder order,
                                                 CustomerOrderItem item,
                                                 StockEntry entry,
                                                 int quantity) {
        CustomerOrderReservation reservation = new CustomerOrderReservation();
        reservation.setId(id);
        reservation.setOrder(order);
        reservation.setOrderItem(item);
        reservation.setStockEntry(entry);
        reservation.setQuantity(quantity);
        return reservation;
    }

    private Product product(Long id, String name) {
        Category category = new Category();
        category.setId(1L);
        category.setName("Nabial");
        category.setCode("NAB");

        Product product = new Product();
        product.setId(id);
        product.setName(name);
        product.setCategory(category);
        product.setUnit(UnitType.SZT);
        product.setBarcode("590" + id);
        product.setMinStockLevel(5);
        product.setActive(true);
        return product;
    }

    private StockEntry stockEntry(Long id, Product product, int current, int reserved, LocalDate expiryDate) {
        StockEntry entry = new StockEntry();
        entry.setId(id);
        entry.setProduct(product);
        entry.setBatchNo("B-" + id);
        entry.setQuantityInitial(current);
        entry.setQuantityCurrent(current);
        entry.setQuantityReserved(reserved);
        entry.setExpiryDate(expiryDate);
        entry.setReceivedDate(LocalDate.of(2026, 5, 1));
        entry.setSupplier("SUP");
        entry.setPurchasePrice(new BigDecimal("3.50"));
        return entry;
    }
}
