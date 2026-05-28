package com.project.warehouse.service;

import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.inventory.application.InventoryCountService;
import com.project.warehouse.inventory.dto.CountInventoryItemRequest;
import com.project.warehouse.inventory.dto.CreateInventoryCountRequest;
import com.project.warehouse.inventory.dto.InventoryCountResponse;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.catalog.category.domain.Category;
import com.project.warehouse.inventory.domain.InventoryCount;
import com.project.warehouse.inventory.domain.InventoryCountItem;
import com.project.warehouse.inventory.domain.InventoryCountStatus;
import com.project.warehouse.stock.domain.MovementType;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.stock.domain.StockMovement;
import com.project.warehouse.catalog.product.domain.UnitType;
import com.project.warehouse.inventory.infrastructure.InventoryCountRepository;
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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryCountServiceTest {

    @Mock
    private InventoryCountRepository countRepository;

    @Mock
    private StockEntryRepository stockEntryRepository;

    @Mock
    private StockMovementRepository stockMovementRepository;

    @Mock
    private TimeService timeService;

    @InjectMocks
    private InventoryCountService inventoryCountService;

    @BeforeEach
    void setUp() {
        lenient().when(timeService.nowDateTime()).thenReturn(LocalDateTime.of(2026, 5, 24, 10, 0));
    }

    @Test
    void create_shouldCreateOpenCountWithSystemQuantities() {
        StockEntry first = stockEntry(1L, 10);
        StockEntry second = stockEntry(2L, null);
        when(stockEntryRepository.findById(1L)).thenReturn(Optional.of(first));
        when(stockEntryRepository.findById(2L)).thenReturn(Optional.of(second));
        when(countRepository.save(any(InventoryCount.class))).thenAnswer(invocation -> {
            InventoryCount count = invocation.getArgument(0);
            count.setId(10L);
            count.getItems().get(0).setId(100L);
            count.getItems().get(1).setId(101L);
            return count;
        });

        InventoryCountResponse result = inventoryCountService.create(new CreateInventoryCountRequest(List.of(1L, 2L)));

        assertEquals(10L, result.id());
        assertEquals(InventoryCountStatus.OPEN, result.status());
        assertEquals(2, result.items().size());
        assertEquals(10, result.items().get(0).systemQuantity());
        assertEquals(0, result.items().get(1).systemQuantity());
    }

    @Test
    void countItem_shouldSetCountedQuantityAndStatusCounted() {
        InventoryCount count = inventoryCount(10L, InventoryCountStatus.OPEN, inventoryItem(100L, stockEntry(1L, 10), 10, null));
        when(countRepository.findById(10L)).thenReturn(Optional.of(count));

        InventoryCountResponse result = inventoryCountService.countItem(10L, 100L, new CountInventoryItemRequest(7));

        assertEquals(InventoryCountStatus.COUNTED, result.status());
        assertEquals(7, result.items().get(0).countedQuantity());
        assertEquals(-3, result.items().get(0).difference());
        assertNotNull(result.countedAt());
    }

    @Test
    void approve_shouldCreateAdjustmentMovementAndUpdateStockQuantity() {
        StockEntry entry = stockEntry(1L, 10);
        InventoryCount count = inventoryCount(10L, InventoryCountStatus.COUNTED, inventoryItem(100L, entry, 10, 7));
        when(countRepository.findById(10L)).thenReturn(Optional.of(count));

        InventoryCountResponse result = inventoryCountService.approve(10L);

        assertEquals(InventoryCountStatus.APPROVED, result.status());
        assertEquals(7, entry.getQuantityCurrent());
        assertNotNull(result.approvedAt());

        ArgumentCaptor<StockMovement> movementCaptor = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository).save(movementCaptor.capture());
        assertEquals(MovementType.ADJUSTMENT, movementCaptor.getValue().getMovementType());
        assertEquals(-3, movementCaptor.getValue().getQuantity());
        assertEquals("INVENTORY:IC-1", movementCaptor.getValue().getReason());
    }

    @Test
    void approve_shouldRejectWhenAnyItemIsNotCounted() {
        InventoryCount count = inventoryCount(10L, InventoryCountStatus.COUNTED, inventoryItem(100L, stockEntry(1L, 10), 10, null));
        when(countRepository.findById(10L)).thenReturn(Optional.of(count));

        assertThrows(ConflictException.class, () -> inventoryCountService.approve(10L));
        verify(stockMovementRepository, never()).save(any(StockMovement.class));
    }

    @Test
    void cancel_shouldRejectApprovedCount() {
        InventoryCount count = inventoryCount(10L, InventoryCountStatus.APPROVED, inventoryItem(100L, stockEntry(1L, 10), 10, 10));
        when(countRepository.findById(10L)).thenReturn(Optional.of(count));

        assertThrows(ConflictException.class, () -> inventoryCountService.cancel(10L));
    }

    private InventoryCount inventoryCount(Long id, InventoryCountStatus status, InventoryCountItem item) {
        InventoryCount count = new InventoryCount();
        count.setId(id);
        count.setCountNo("IC-1");
        count.setStatus(status);
        count.addItem(item);
        return count;
    }

    private InventoryCountItem inventoryItem(Long id, StockEntry entry, int systemQuantity, Integer countedQuantity) {
        InventoryCountItem item = new InventoryCountItem();
        item.setId(id);
        item.setStockEntry(entry);
        item.setSystemQuantity(systemQuantity);
        item.setCountedQuantity(countedQuantity);
        return item;
    }

    private StockEntry stockEntry(Long id, Integer current) {
        Product product = product(1L);
        StockEntry entry = new StockEntry();
        entry.setId(id);
        entry.setProduct(product);
        entry.setBatchNo("B-" + id);
        entry.setQuantityInitial(current == null ? 0 : current);
        entry.setQuantityCurrent(current);
        entry.setQuantityReserved(0);
        entry.setExpiryDate(LocalDate.of(2026, 6, 1));
        entry.setReceivedDate(LocalDate.of(2026, 5, 1));
        entry.setSupplier("SUP");
        entry.setPurchasePrice(new BigDecimal("3.50"));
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