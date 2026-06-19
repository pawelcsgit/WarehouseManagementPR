package com.project.warehouse.service;

import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.catalog.category.domain.Category;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.catalog.product.domain.UnitType;
import com.project.warehouse.catalog.supplier.application.SupplierResolverService;
import com.project.warehouse.catalog.supplier.domain.Supplier;
import com.project.warehouse.location.domain.WarehouseLocation;
import com.project.warehouse.stock.dto.DisposeStockEntryRequest;
import com.project.warehouse.location.application.WarehouseLocationCapacityService;
import com.project.warehouse.orders.customer.domain.CustomerOrder;
import com.project.warehouse.orders.customer.domain.CustomerOrderItem;
import com.project.warehouse.orders.customer.domain.CustomerOrderReservation;
import com.project.warehouse.stock.application.StockService;
import com.project.warehouse.stock.dto.IssueStockByBarcodeRequest;
import com.project.warehouse.stock.dto.IssueStockByBatchRequest;
import com.project.warehouse.stock.dto.IssueStockRequest;
import com.project.warehouse.stock.dto.IssueStockResponse;
import com.project.warehouse.stock.dto.MoveStockEntryLocationRequest;
import com.project.warehouse.stock.dto.ReceiveStockByBarcodeRequest;
import com.project.warehouse.stock.dto.ReceiveStockRequest;
import com.project.warehouse.stock.dto.StockMovementResponse;
import com.project.warehouse.stock.dto.StockEntryTimelineEventResponse;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.InsufficientStockException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.shared.idempotency.domain.IdempotencyRecord;
import com.project.warehouse.shared.idempotency.infrastructure.IdempotencyRecordRepository;
import com.project.warehouse.orders.customer.infrastructure.CustomerOrderReservationRepository;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.stock.domain.*;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import com.project.warehouse.stock.infrastructure.StockMovementRepository;
import com.project.warehouse.location.infrastructure.WarehouseLocationRepository;
import com.project.warehouse.tasks.putaway.application.PutawayTaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StockServiceTest {

    @Mock
    private StockEntryRepository stockEntryRepository;

    @Mock
    private StockMovementRepository stockMovementRepository;

    @Mock
    private CustomerOrderReservationRepository reservationRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private IdempotencyRecordRepository idempotencyRecordRepository;

    @Mock
    private TimeService timeService;

    @Mock
    private SupplierResolverService supplierResolverService;

    @Mock
    private WarehouseLocationRepository locationRepository;

    @Mock
    private PutawayTaskService putawayTaskService;

    @Mock
    private WarehouseLocationCapacityService capacityService;

    @InjectMocks
    private StockService stockService;

    @BeforeEach
    void setUp() {
        lenient().when(timeService.nowDate()).thenReturn(LocalDate.of(2026, 5, 12));
        lenient().when(timeService.nowDateTime()).thenReturn(LocalDateTime.of(2026, 5, 12, 12, 0));
        lenient().when(idempotencyRecordRepository.findByIdempotencyKey(anyString())).thenReturn(Optional.empty());
        lenient().when(idempotencyRecordRepository.saveAndFlush(any(IdempotencyRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void receive_shouldThrowWhenProductMissing() {
        ReceiveStockRequest request = new ReceiveStockRequest(99L, "B1", 10, LocalDate.now().plusDays(5), LocalDate.now(), "ABC", new BigDecimal("2.50"));
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> stockService.receive(request));
    }

    @Test
    void receiveByBarcode_shouldResolveProductAndReceiveStock() {
        Product product = product(1L);
        ReceiveStockByBarcodeRequest request = new ReceiveStockByBarcodeRequest(
                "5900000000001", "B1", 10, LocalDate.now().plusDays(5), LocalDate.now(), "ABC", new BigDecimal("2.50")
        );
        when(productRepository.findByBarcode("5900000000001")).thenReturn(Optional.of(product));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(supplierResolverService.findOrCreateByName("ABC")).thenReturn(supplier("ABC"));
        when(stockEntryRepository.save(any(StockEntry.class))).thenAnswer(invocation -> {
            StockEntry entry = invocation.getArgument(0);
            entry.setId(10L);
            return entry;
        });

        assertEquals(10L, stockService.receiveByBarcode(request).id());
        verify(stockMovementRepository).save(any(StockMovement.class));
    }

    @Test
    void deleteEntry_shouldThrowWhenHasMovements() {
        StockEntry entry = stockEntry(1L, 10, 10, LocalDate.now().plusDays(10));
        when(stockEntryRepository.findById(1L)).thenReturn(Optional.of(entry));
        when(stockMovementRepository.existsByStockEntryId(1L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> stockService.deleteEntry(1L));
        verify(stockEntryRepository, never()).delete(any(StockEntry.class));
    }

    @Test
    void issue_shouldThrowWhenInsufficientStock() {
        Product product = product(1L);
        IssueStockRequest request = new IssueStockRequest(1L, 20, "ORDER");

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(stockEntryRepository.findFifoEntriesForUpdate(eq(1L), any(LocalDate.class))).thenReturn(List.of(
                stockEntry(1L, 5, 5, LocalDate.now().plusDays(2)),
                stockEntry(2L, 4, 4, LocalDate.now().plusDays(3))
        ));

        assertThrows(InsufficientStockException.class, () -> stockService.issue(request));
    }

    @Test
    void issue_shouldSkipZeroAndNullQuantities() {
        Product product = product(1L);
        IssueStockRequest request = new IssueStockRequest(1L, 4, "ORDER");

        StockEntry zero = stockEntry(1L, 5, 0, LocalDate.now().plusDays(1));
        StockEntry nullQty = stockEntry(2L, 5, 5, LocalDate.now().plusDays(2));
        nullQty.setQuantityCurrent(null);
        StockEntry usable = stockEntry(3L, 10, 10, LocalDate.now().plusDays(3));

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(stockEntryRepository.findFifoEntriesForUpdate(eq(1L), any(LocalDate.class))).thenReturn(List.of(zero, nullQty, usable));
        when(stockEntryRepository.findByProductIdOrderByExpiryDateAscReceivedDateAscIdAsc(1L)).thenReturn(List.of(zero, nullQty, usable));

        IssueStockResponse result = stockService.issue(request);

        assertEquals(4, result.issuedQuantity());
        assertEquals(6, result.remainingQuantity());
        verify(stockMovementRepository, times(1)).save(any(StockMovement.class));
    }

    @Test
    void issue_shouldIssueUsingFifoAndReturnRemaining() {
        Product product = product(1L);
        IssueStockRequest request = new IssueStockRequest(1L, 7, "ORDER");

        StockEntry first = stockEntry(1L, 5, 5, LocalDate.now().plusDays(2));
        StockEntry second = stockEntry(2L, 10, 10, LocalDate.now().plusDays(5));

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(stockEntryRepository.findFifoEntriesForUpdate(eq(1L), any(LocalDate.class))).thenReturn(List.of(first, second));
        when(stockEntryRepository.findByProductIdOrderByExpiryDateAscReceivedDateAscIdAsc(1L)).thenReturn(List.of(first, second));

        IssueStockResponse result = stockService.issue(request);

        assertEquals(7, result.requestedQuantity());
        assertEquals(7, result.issuedQuantity());
        assertEquals(8, result.remainingQuantity());
        verify(stockMovementRepository, times(2)).save(any(StockMovement.class));
    }

    @Test
    void issueByBarcode_shouldResolveProductAndUseFifo() {
        Product product = product(1L);
        IssueStockByBarcodeRequest request = new IssueStockByBarcodeRequest("5900000000001", 3, "SCAN");

        when(productRepository.findByBarcode("5900000000001")).thenReturn(Optional.of(product));
        when(idempotencyRecordRepository.findByIdempotencyKey("scan-key")).thenReturn(Optional.of(completedRecord()));

        IssueStockResponse result = stockService.issueByBarcode(request, "scan-key");

        assertEquals(1L, result.productId());
        verify(stockEntryRepository, never()).findFifoEntriesForUpdate(eq(1L), any(LocalDate.class));
    }

    @Test
    void disposeEntry_shouldCreateDisposalMovementForExpiredEntry() {
        Product product = product(1L);
        StockEntry entry = stockEntry(1L, 10, 7, LocalDate.of(2026, 5, 1));
        entry.setProduct(product);
        entry.setQuantityReserved(0);

        when(stockEntryRepository.findById(1L)).thenReturn(Optional.of(entry));
        when(stockMovementRepository.save(any(StockMovement.class))).thenAnswer(invocation -> {
            StockMovement movement = invocation.getArgument(0);
            movement.setId(50L);
            return movement;
        });

        StockMovementResponse result = stockService.disposeEntry(1L, new DisposeStockEntryRequest("expired"));

        assertEquals(MovementType.DISPOSAL, result.movementType());
        assertEquals(7, result.quantity());
        assertEquals("DISPOSAL:expired", result.reason());
        assertEquals(0, entry.getQuantityCurrent());

        ArgumentCaptor<StockMovement> movementCaptor = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository).save(movementCaptor.capture());
        assertEquals(MovementType.DISPOSAL, movementCaptor.getValue().getMovementType());
    }

    @Test
    void disposeEntry_shouldRejectNotExpiredEntry() {
        StockEntry entry = stockEntry(1L, 10, 7, LocalDate.of(2026, 5, 20));
        when(stockEntryRepository.findById(1L)).thenReturn(Optional.of(entry));

        assertThrows(BadRequestException.class, () -> stockService.disposeEntry(1L, new DisposeStockEntryRequest("test")));
        verify(stockMovementRepository, never()).save(any(StockMovement.class));
    }

    @Test
    void issue_shouldUseOnlyAvailableQuantityWhenStockIsReserved() {
        Product product = product(1L);
        IssueStockRequest request = new IssueStockRequest(1L, 6, "ORDER");

        StockEntry reserved = stockEntry(1L, 10, 10, LocalDate.now().plusDays(2));
        reserved.setQuantityReserved(8);
        StockEntry free = stockEntry(2L, 10, 10, LocalDate.now().plusDays(3));
        free.setQuantityReserved(0);

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(stockEntryRepository.findFifoEntriesForUpdate(eq(1L), any(LocalDate.class))).thenReturn(List.of(reserved, free));
        when(stockEntryRepository.findByProductIdOrderByExpiryDateAscReceivedDateAscIdAsc(1L)).thenReturn(List.of(reserved, free));

        IssueStockResponse result = stockService.issue(request);

        assertEquals(6, result.issuedQuantity());
        assertEquals(8, reserved.getQuantityCurrent());
        assertEquals(8, reserved.getQuantityReserved());
        assertEquals(6, free.getQuantityCurrent());
        verify(stockMovementRepository, times(2)).save(any(StockMovement.class));
    }

    @Test
    void moveEntry_shouldSetLocationAndCreateTransferMovement() {
        Product product = product(1L);
        StockEntry entry = stockEntry(1L, 10, 10, LocalDate.now().plusDays(10));
        entry.setProduct(product);
        WarehouseLocation location = location(5L, "A-01-02");

        when(stockEntryRepository.findById(1L)).thenReturn(Optional.of(entry));
        when(locationRepository.findById(5L)).thenReturn(Optional.of(location));

        assertEquals("A-01-02", stockService.moveEntry(1L, new MoveStockEntryLocationRequest(5L, null)).locationCode());
        assertEquals(location, entry.getLocation());

        ArgumentCaptor<StockMovement> movementCaptor = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository).save(movementCaptor.capture());
        assertEquals(MovementType.TRANSFER, movementCaptor.getValue().getMovementType());
        assertEquals(0, movementCaptor.getValue().getQuantity());
        assertEquals("TRANSFER:A-01-02", movementCaptor.getValue().getReason());
    }

    @Test
    void disposeEntry_shouldRejectReservedEntry() {
        StockEntry entry = stockEntry(1L, 10, 7, LocalDate.of(2026, 5, 1));
        entry.setQuantityReserved(2);
        when(stockEntryRepository.findById(1L)).thenReturn(Optional.of(entry));

        assertThrows(ConflictException.class, () -> stockService.disposeEntry(1L, new DisposeStockEntryRequest("reserved")));
        verify(stockMovementRepository, never()).save(any(StockMovement.class));
    }

    @Test
    void getEntries_shouldPassSupplierLocationStatusFiltersToRepository() {
        when(stockEntryRepository.searchEntries(eq(1L), eq(2L), eq(3L), eq(BatchStatus.ACTIVE), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of()));

        stockService.getEntries(1L, 2L, 3L, BatchStatus.ACTIVE, PageRequest.of(0, 10));

        verify(stockEntryRepository).searchEntries(eq(1L), eq(2L), eq(3L), eq(BatchStatus.ACTIVE), any(PageRequest.class));
    }

    @Test
    void searchMovements_shouldPassFiltersToRepository() {
        when(stockMovementRepository.searchMovements(
                eq(1L),
                eq(2L),
                eq(MovementType.OUT),
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                eq("ORDER"),
                any(PageRequest.class)
        )).thenReturn(new PageImpl<>(List.of()));

        stockService.searchMovements(
                1L,
                2L,
                MovementType.OUT,
                LocalDateTime.of(2026, 5, 1, 0, 0),
                LocalDateTime.of(2026, 5, 31, 23, 59),
                " ORDER ",
                PageRequest.of(0, 10)
        );

        verify(stockMovementRepository).searchMovements(
                eq(1L),
                eq(2L),
                eq(MovementType.OUT),
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                eq("ORDER"),
                any(PageRequest.class)
        );
    }

    @Test
    void getMovements_shouldMapResults() {
        StockMovement m = new StockMovement();
        m.setId(1L);
        m.setProduct(product(1L));
        m.setStockEntry(stockEntry(1L, 1, 1, LocalDate.now().plusDays(2)));
        m.setMovementType(MovementType.IN);
        m.setQuantity(3);
        m.setMovedAt(LocalDateTime.now());
        m.setReason("RECEIVE");
        m.setOperationId("op-1");

        when(stockMovementRepository.findByProductIdOrderByMovedAtDesc(1L)).thenReturn(List.of(m));

        List<StockMovementResponse> result = stockService.getMovements(1L);

        assertEquals(1, result.size());
        assertEquals(MovementType.IN, result.get(0).movementType());
        assertEquals(3, result.get(0).quantity());
    }


    @Test
    void getEntryTimeline_shouldMergeMovementsAndReservations() {
        StockEntry entry = stockEntry(1L, 10, 6, LocalDate.of(2026, 6, 1));
        StockMovement receive = movement(11L, entry, MovementType.IN, 10, LocalDateTime.of(2026, 5, 10, 8, 0), "RECEIVE");
        StockMovement issue = movement(12L, entry, MovementType.OUT, 4, LocalDateTime.of(2026, 5, 12, 12, 0), "ORDER:ORD-1");
        CustomerOrderReservation reservation = reservation(21L, entry, 4, "ORD-1", LocalDateTime.of(2026, 5, 11, 9, 0));

        when(stockEntryRepository.findById(1L)).thenReturn(Optional.of(entry));
        when(stockMovementRepository.findByStockEntryIdOrderByMovedAtAscIdAsc(1L)).thenReturn(List.of(receive, issue));
        when(reservationRepository.findByStockEntryIdOrderByCreatedAtAscIdAsc(1L)).thenReturn(List.of(reservation));

        List<StockEntryTimelineEventResponse> result = stockService.getEntryTimeline(1L);

        assertEquals(3, result.size());
        assertEquals("RECEIVE", result.get(0).eventType());
        assertEquals("RESERVATION_CREATED", result.get(1).eventType());
        assertEquals("ISSUE", result.get(2).eventType());
        assertEquals("ORD-1", result.get(1).orderNo());
    }

    @Test
    void issueByBatch_shouldIssueExactBatchAndCreateMovement() {
        Product product = product(1L);
        IssueStockByBatchRequest request = new IssueStockByBatchRequest("5900000000001", "B-7", 4, "SCAN");
        StockEntry entry = stockEntry(7L, 10, 10, LocalDate.now().plusDays(5));
        entry.setBatchNo("B-7");
        entry.setQuantityReserved(2);

        when(productRepository.findByBarcode("5900000000001")).thenReturn(Optional.of(product));
        when(stockEntryRepository.findByProductIdAndBatchNo(1L, "B-7")).thenReturn(Optional.of(entry));
        when(stockEntryRepository.findByProductIdOrderByExpiryDateAscReceivedDateAscIdAsc(1L)).thenReturn(List.of(entry));

        IssueStockResponse result = stockService.issueByBatch(request, "batch-key");

        assertEquals("batch-key", result.operationId());
        assertEquals(1L, result.productId());
        assertEquals(4, result.requestedQuantity());
        assertEquals(4, result.issuedQuantity());
        assertEquals(6, result.remainingQuantity());
        assertEquals(6, entry.getQuantityCurrent());
        assertEquals(BatchStatus.ACTIVE, entry.getStatus());

        ArgumentCaptor<StockMovement> movementCaptor = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository).save(movementCaptor.capture());
        assertEquals(MovementType.OUT, movementCaptor.getValue().getMovementType());
        assertEquals(entry, movementCaptor.getValue().getStockEntry());
        assertEquals(4, movementCaptor.getValue().getQuantity());
        assertEquals("SCAN", movementCaptor.getValue().getReason());
        assertEquals("batch-key", movementCaptor.getValue().getOperationId());
    }

    @Test
    void issueByBatch_shouldMarkBatchDisposedWhenQuantityDropsToZero() {
        Product product = product(1L);
        IssueStockByBatchRequest request = new IssueStockByBatchRequest("5900000000001", "B-7", 6, "WZ:1");
        StockEntry entry = stockEntry(7L, 6, 6, LocalDate.now().plusDays(5));
        entry.setBatchNo("B-7");
        entry.setQuantityReserved(0);

        when(productRepository.findByBarcode("5900000000001")).thenReturn(Optional.of(product));
        when(stockEntryRepository.findByProductIdAndBatchNo(1L, "B-7")).thenReturn(Optional.of(entry));
        when(stockEntryRepository.findByProductIdOrderByExpiryDateAscReceivedDateAscIdAsc(1L)).thenReturn(List.of(entry));

        IssueStockResponse result = stockService.issueByBatch(request, "batch-key");

        assertEquals(0, result.remainingQuantity());
        assertEquals(0, entry.getQuantityCurrent());
        assertEquals(BatchStatus.DISPOSED, entry.getStatus());
    }

    @Test
    void issueByBatch_shouldRejectInsufficientAvailableQuantity() {
        Product product = product(1L);
        IssueStockByBatchRequest request = new IssueStockByBatchRequest("5900000000001", "B-7", 6, "SCAN");
        StockEntry entry = stockEntry(7L, 10, 10, LocalDate.now().plusDays(5));
        entry.setBatchNo("B-7");
        entry.setQuantityReserved(5);

        when(productRepository.findByBarcode("5900000000001")).thenReturn(Optional.of(product));
        when(stockEntryRepository.findByProductIdAndBatchNo(1L, "B-7")).thenReturn(Optional.of(entry));

        assertThrows(InsufficientStockException.class, () -> stockService.issueByBatch(request, "batch-key"));
        assertEquals(10, entry.getQuantityCurrent());
        verify(stockMovementRepository, never()).save(any(StockMovement.class));
    }

    @Test
    void issueByBatch_shouldRejectExpiredBatch() {
        Product product = product(1L);
        IssueStockByBatchRequest request = new IssueStockByBatchRequest("5900000000001", "B-7", 1, "SCAN");
        StockEntry entry = stockEntry(7L, 10, 10, LocalDate.of(2026, 5, 1));
        entry.setBatchNo("B-7");
        entry.setQuantityReserved(0);

        when(productRepository.findByBarcode("5900000000001")).thenReturn(Optional.of(product));
        when(stockEntryRepository.findByProductIdAndBatchNo(1L, "B-7")).thenReturn(Optional.of(entry));

        assertThrows(ConflictException.class, () -> stockService.issueByBatch(request, "batch-key"));
        assertEquals(10, entry.getQuantityCurrent());
        verify(stockMovementRepository, never()).save(any(StockMovement.class));
    }

    @Test
    void issueByBatch_shouldThrowWhenBatchDoesNotExistForProduct() {
        Product product = product(1L);
        IssueStockByBatchRequest request = new IssueStockByBatchRequest("5900000000001", "MISSING", 1, "SCAN");

        when(productRepository.findByBarcode("5900000000001")).thenReturn(Optional.of(product));
        when(stockEntryRepository.findByProductIdAndBatchNo(1L, "MISSING")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> stockService.issueByBatch(request, "batch-key"));
        verify(stockMovementRepository, never()).save(any(StockMovement.class));
    }

    private Supplier supplier(String name) {
        Supplier supplier = new Supplier();
        supplier.setId(1L);
        supplier.setName(name);
        supplier.setActive(true);
        return supplier;
    }

    private WarehouseLocation location(Long id, String code) {
        WarehouseLocation location = new WarehouseLocation();
        location.setId(id);
        location.setCode(code);
        location.setName("Location " + code);
        location.setActive(true);
        return location;
    }

    private Product product(Long id) {
        Category c = new Category();
        c.setId(1L);
        c.setName("Nabial");
        c.setCode("NAB");

        Product p = new Product();
        p.setId(id);
        p.setName("Mleko");
        p.setCategory(c);
        p.setUnit(UnitType.SZT);
        p.setBarcode("5900000000001");
        p.setMinStockLevel(5);
        p.setActive(true);
        return p;
    }

    private StockEntry stockEntry(Long id, int initial, Integer current, LocalDate expiry) {
        StockEntry se = new StockEntry();
        se.setId(id);
        se.setProduct(product(1L));
        se.setBatchNo("B-" + id);
        se.setQuantityInitial(initial);
        se.setQuantityCurrent(current);
        se.setExpiryDate(expiry);
        se.setReceivedDate(LocalDate.now().minusDays(1));
        se.setSupplier("SUP");
        se.setPurchasePrice(new BigDecimal("3.50"));
        se.setCreatedAt(LocalDateTime.now());
        return se;
    }


    private StockMovement movement(Long id, StockEntry entry, MovementType type, int quantity, LocalDateTime movedAt, String reason) {
        StockMovement movement = new StockMovement();
        movement.setId(id);
        movement.setProduct(entry.getProduct());
        movement.setStockEntry(entry);
        movement.setMovementType(type);
        movement.setQuantity(quantity);
        movement.setMovedAt(movedAt);
        movement.setReason(reason);
        movement.setOperationId("op-" + id);
        return movement;
    }

    private CustomerOrderReservation reservation(Long id, StockEntry entry, int quantity, String orderNo, LocalDateTime createdAt) {
        CustomerOrder order = new CustomerOrder();
        order.setId(100L);
        order.setOrderNo(orderNo);
        order.setCustomerName("Client");

        CustomerOrderItem item = new CustomerOrderItem();
        item.setId(101L);
        item.setOrder(order);
        item.setProduct(entry.getProduct());
        item.setRequestedQuantity(quantity);
        item.setReservedQuantity(quantity);
        item.setIssuedQuantity(0);

        CustomerOrderReservation reservation = new CustomerOrderReservation();
        reservation.setId(id);
        reservation.setOrder(order);
        reservation.setOrderItem(item);
        reservation.setStockEntry(entry);
        reservation.setQuantity(quantity);
        reservation.setCreatedAt(createdAt);
        return reservation;
    }

    private IdempotencyRecord completedRecord() {
        IdempotencyRecord record = new IdempotencyRecord();
        record.setIdempotencyKey("scan-key");
        record.setOperationType("STOCK_ISSUE");
        record.setRequestHash("5673ad8f6ae6ac16aa1153c3aff52cc1f8956c098664e8776c27244b668e6acc");
        record.setStatus(IdempotencyRecord.STATUS_COMPLETED);
        record.setOperationId("op-1");
        record.setProductId(1L);
        record.setRequestedQuantity(3);
        record.setIssuedQuantity(3);
        record.setRemainingQuantity(2);
        return record;
    }
}
