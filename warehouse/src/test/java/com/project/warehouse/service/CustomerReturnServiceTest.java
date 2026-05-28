package com.project.warehouse.service;

import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.quality.application.QualityInspectionService;
import com.project.warehouse.returns.application.CustomerReturnService;
import com.project.warehouse.returns.dto.CreateCustomerReturnRequest;
import com.project.warehouse.returns.dto.CustomerReturnResponse;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.stock.domain.BatchStatus;
import com.project.warehouse.catalog.category.domain.Category;
import com.project.warehouse.orders.customer.domain.CustomerOrder;
import com.project.warehouse.returns.domain.CustomerReturn;
import com.project.warehouse.returns.domain.CustomerReturnQuality;
import com.project.warehouse.stock.domain.MovementType;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.stock.domain.StockMovement;
import com.project.warehouse.catalog.product.domain.UnitType;
import com.project.warehouse.orders.customer.infrastructure.CustomerOrderRepository;
import com.project.warehouse.returns.infrastructure.CustomerReturnRepository;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import com.project.warehouse.stock.infrastructure.StockMovementRepository;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerReturnServiceTest {

    @Mock
    private CustomerReturnRepository returnRepository;

    @Mock
    private CustomerOrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private StockEntryRepository stockEntryRepository;

    @Mock
    private StockMovementRepository stockMovementRepository;

    @Mock
    private TimeService timeService;

    @Mock
    private QualityInspectionService qualityInspectionService;

    @InjectMocks
    private CustomerReturnService returnService;

    @BeforeEach
    void setUp() {
        lenient().when(timeService.nowDate()).thenReturn(LocalDate.of(2026, 5, 24));
        lenient().when(timeService.nowDateTime()).thenReturn(LocalDateTime.of(2026, 5, 24, 10, 0));
    }

    @Test
    void create_shouldIncreaseExistingBatchAndCreateReturnMovement() {
        Product product = product(1L);
        CustomerOrder order = order(5L, "ORD-5");
        StockEntry entry = stockEntry(10L, product, 7);
        CreateCustomerReturnRequest request = new CreateCustomerReturnRequest(
                5L,
                1L,
                10L,
                3,
                CustomerReturnQuality.OK,
                null,
                null,
                null,
                "client return"
        );

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(orderRepository.findById(5L)).thenReturn(Optional.of(order));
        when(stockEntryRepository.findById(10L)).thenReturn(Optional.of(entry));
        when(returnRepository.save(any(CustomerReturn.class))).thenAnswer(invocation -> {
            CustomerReturn customerReturn = invocation.getArgument(0);
            customerReturn.setId(20L);
            return customerReturn;
        });

        CustomerReturnResponse result = returnService.create(request);

        assertEquals(20L, result.id());
        assertEquals(10, entry.getQuantityCurrent());
        assertEquals(BatchStatus.ACTIVE, entry.getStatus());
        assertEquals(5L, result.orderId());
        verify(qualityInspectionService, never()).createPendingInspection(any(CustomerReturn.class));

        ArgumentCaptor<StockMovement> movementCaptor = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository).save(movementCaptor.capture());
        assertEquals(MovementType.RETURN, movementCaptor.getValue().getMovementType());
        assertEquals(3, movementCaptor.getValue().getQuantity());
        assertTrue(movementCaptor.getValue().getReason().startsWith("RETURN:RET-"));
    }

    @Test
    void create_shouldCreateNewBatchWhenStockEntryIsMissing() {
        Product product = product(1L);
        CreateCustomerReturnRequest request = new CreateCustomerReturnRequest(
                null,
                1L,
                null,
                4,
                CustomerReturnQuality.OK,
                "RET-B-1",
                LocalDate.of(2026, 6, 30),
                new BigDecimal("2.50"),
                null
        );

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(stockEntryRepository.save(any(StockEntry.class))).thenAnswer(invocation -> {
            StockEntry entry = invocation.getArgument(0);
            entry.setId(30L);
            return entry;
        });
        when(returnRepository.save(any(CustomerReturn.class))).thenAnswer(invocation -> {
            CustomerReturn customerReturn = invocation.getArgument(0);
            customerReturn.setId(20L);
            return customerReturn;
        });

        CustomerReturnResponse result = returnService.create(request);

        assertEquals(30L, result.stockEntryId());
        ArgumentCaptor<StockEntry> entryCaptor = ArgumentCaptor.forClass(StockEntry.class);
        verify(stockEntryRepository).save(entryCaptor.capture());
        assertEquals("CUSTOMER_RETURN", entryCaptor.getValue().getSupplier());
        assertEquals(4, entryCaptor.getValue().getQuantityCurrent());
        assertEquals(BatchStatus.ACTIVE, entryCaptor.getValue().getStatus());
    }

    @Test
    void create_shouldSetQuarantineStatusForDamagedReturn() {
        Product product = product(1L);
        StockEntry entry = stockEntry(10L, product, 7);
        CreateCustomerReturnRequest request = existingEntryRequest(CustomerReturnQuality.DAMAGED);

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(stockEntryRepository.findById(10L)).thenReturn(Optional.of(entry));
        when(returnRepository.save(any(CustomerReturn.class))).thenAnswer(invocation -> {
            CustomerReturn customerReturn = invocation.getArgument(0);
            customerReturn.setId(20L);
            return customerReturn;
        });

        returnService.create(request);

        assertEquals(BatchStatus.QUARANTINE, entry.getStatus());
        verify(qualityInspectionService).createPendingInspection(any(CustomerReturn.class));
    }

    @Test
    void create_shouldSetExpiredStatusForExpiredReturn() {
        Product product = product(1L);
        StockEntry entry = stockEntry(10L, product, 7);
        CreateCustomerReturnRequest request = existingEntryRequest(CustomerReturnQuality.EXPIRED);

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(stockEntryRepository.findById(10L)).thenReturn(Optional.of(entry));
        when(returnRepository.save(any(CustomerReturn.class))).thenAnswer(invocation -> {
            CustomerReturn customerReturn = invocation.getArgument(0);
            customerReturn.setId(20L);
            return customerReturn;
        });

        returnService.create(request);

        assertEquals(BatchStatus.EXPIRED, entry.getStatus());
    }

    @Test
    void create_shouldRequireExpiryDateForNewBatch() {
        Product product = product(1L);
        CreateCustomerReturnRequest request = new CreateCustomerReturnRequest(
                null,
                1L,
                null,
                4,
                CustomerReturnQuality.OK,
                "RET-B-1",
                null,
                BigDecimal.ONE,
                null
        );
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertThrows(BadRequestException.class, () -> returnService.create(request));
        verify(stockEntryRepository, never()).save(any(StockEntry.class));
    }

    private CreateCustomerReturnRequest existingEntryRequest(CustomerReturnQuality quality) {
        return new CreateCustomerReturnRequest(
                null,
                1L,
                10L,
                2,
                quality,
                null,
                null,
                null,
                null
        );
    }

    private CustomerOrder order(Long id, String orderNo) {
        CustomerOrder order = new CustomerOrder();
        order.setId(id);
        order.setOrderNo(orderNo);
        order.setCustomerName("Customer");
        return order;
    }

    private StockEntry stockEntry(Long id, Product product, int current) {
        StockEntry entry = new StockEntry();
        entry.setId(id);
        entry.setProduct(product);
        entry.setBatchNo("B-" + id);
        entry.setQuantityInitial(current);
        entry.setQuantityCurrent(current);
        entry.setQuantityReserved(0);
        entry.setExpiryDate(LocalDate.of(2026, 6, 1));
        entry.setReceivedDate(LocalDate.of(2026, 5, 1));
        entry.setSupplier("SUP");
        entry.setPurchasePrice(new BigDecimal("3.50"));
        entry.setStatus(BatchStatus.ACTIVE);
        return entry;
    }

    private Product product(Long id) {
        Category category = new Category();
        category.setId(1L);
        category.setCode("NAB");
        category.setName("Nabial");

        Product product = new Product();
        product.setId(id);
        product.setName("Mleko");
        product.setCategory(category);
        product.setUnit(UnitType.SZT);
        product.setBarcode("590" + id);
        product.setActive(true);
        return product;
    }
}