package com.project.warehouse.service;

import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.documents.application.WarehouseDocumentService;
import com.project.warehouse.documents.dto.CreateWarehouseDocumentItemRequest;
import com.project.warehouse.documents.dto.CreateWarehouseDocumentRequest;
import com.project.warehouse.stock.application.StockService;
import com.project.warehouse.stock.dto.IssueStockByBatchRequest;
import com.project.warehouse.stock.dto.IssueStockRequest;
import com.project.warehouse.stock.dto.MoveStockEntryLocationRequest;
import com.project.warehouse.stock.dto.ReceiveStockRequest;
import com.project.warehouse.stock.dto.StockEntryResponse;
import com.project.warehouse.documents.dto.WarehouseDocumentResponse;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.stock.domain.BatchStatus;
import com.project.warehouse.catalog.category.domain.Category;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.catalog.product.domain.UnitType;
import com.project.warehouse.documents.domain.WarehouseDocument;
import com.project.warehouse.documents.domain.WarehouseDocumentItem;
import com.project.warehouse.documents.domain.WarehouseDocumentStatus;
import com.project.warehouse.documents.domain.WarehouseDocumentType;
import com.project.warehouse.location.domain.WarehouseLocation;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import com.project.warehouse.documents.infrastructure.WarehouseDocumentRepository;
import com.project.warehouse.location.infrastructure.WarehouseLocationRepository;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WarehouseDocumentServiceTest {

    @Mock
    private WarehouseDocumentRepository documentRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private StockEntryRepository stockEntryRepository;

    @Mock
    private WarehouseLocationRepository locationRepository;

    @Mock
    private StockService stockService;

    @Mock
    private TimeService timeService;

    @InjectMocks
    private WarehouseDocumentService warehouseDocumentService;

    @BeforeEach
    void setUp() {
        org.mockito.Mockito.lenient().when(timeService.nowDateTime()).thenReturn(LocalDateTime.of(2026, 5, 12, 12, 0));
    }

    @Test
    void create_shouldResolveProductByBarcodeAndCreateDraftDocument() {
        Product product = product(1L, "5900000000001");
        WarehouseLocation target = location(10L, "A-01-01");
        CreateWarehouseDocumentRequest request = new CreateWarehouseDocumentRequest(
                WarehouseDocumentType.PZ,
                "Dostawca ABC",
                null,
                10L,
                "pierwsza dostawa",
                List.of(new CreateWarehouseDocumentItemRequest(
                        null,
                        " 5900000000001 ",
                        null,
                        "B-1",
                        12,
                        LocalDate.of(2026, 6, 1),
                        new BigDecimal("3.50"),
                        null,
                        null
                ))
        );

        when(locationRepository.findById(10L)).thenReturn(Optional.of(target));
        when(productRepository.findByBarcode("5900000000001")).thenReturn(Optional.of(product));
        when(documentRepository.save(any(WarehouseDocument.class))).thenAnswer(invocation -> {
            WarehouseDocument document = invocation.getArgument(0);
            document.setId(99L);
            document.getItems().get(0).setId(199L);
            return document;
        });

        WarehouseDocumentResponse result = warehouseDocumentService.create(request);

        assertEquals(99L, result.id());
        assertEquals("PZ-20260512120000", result.documentNo());
        assertEquals(WarehouseDocumentStatus.DRAFT, result.status());
        assertEquals("Dostawca ABC", result.counterparty());
        assertEquals(1, result.items().size());
        assertEquals(1L, result.items().get(0).productId());
        assertEquals("5900000000001", result.items().get(0).barcode());
    }

    @Test
    void completePz_shouldReceiveStockAndMoveItToTargetLocation() {
        WarehouseDocument document = document(WarehouseDocumentType.PZ, WarehouseDocumentStatus.DRAFT);
        document.setTargetLocation(location(10L, "A-01-01"));
        WarehouseDocumentItem item = item(product(1L, "5900000000001"), 12);
        item.setBatchNo("B-1");
        item.setExpiryDate(LocalDate.of(2026, 6, 1));
        item.setPurchasePrice(new BigDecimal("3.50"));
        document.addItem(item);

        when(documentRepository.findById(1L)).thenReturn(Optional.of(document));
        when(stockService.receive(any(ReceiveStockRequest.class))).thenReturn(stockEntryResponse(100L, item.getProduct()));

        WarehouseDocumentResponse result = warehouseDocumentService.complete(1L);

        assertEquals(WarehouseDocumentStatus.COMPLETED, result.status());
        assertEquals(LocalDateTime.of(2026, 5, 12, 12, 0), result.completedAt());

        ArgumentCaptor<ReceiveStockRequest> receiveCaptor = ArgumentCaptor.forClass(ReceiveStockRequest.class);
        verify(stockService).receive(receiveCaptor.capture());
        assertEquals(1L, receiveCaptor.getValue().productId());
        assertEquals("B-1", receiveCaptor.getValue().batchNo());
        assertEquals(12, receiveCaptor.getValue().quantity());
        assertEquals("Dostawca ABC", receiveCaptor.getValue().supplier());

        ArgumentCaptor<MoveStockEntryLocationRequest> moveCaptor = ArgumentCaptor.forClass(MoveStockEntryLocationRequest.class);
        verify(stockService).moveEntry(org.mockito.Mockito.eq(100L), moveCaptor.capture());
        assertEquals(10L, moveCaptor.getValue().locationId());
        assertEquals("PZ:PZ-20260512120000", moveCaptor.getValue().reason());
    }

    @Test
    void completeWz_shouldIssueExactBatchWhenBatchNoIsPresent() {
        WarehouseDocument document = document(WarehouseDocumentType.WZ, WarehouseDocumentStatus.DRAFT);
        WarehouseDocumentItem item = item(product(1L, "5900000000001"), 5);
        item.setId(20L);
        item.setBatchNo("B-20");
        document.addItem(item);

        when(documentRepository.findById(1L)).thenReturn(Optional.of(document));

        warehouseDocumentService.complete(1L);

        ArgumentCaptor<IssueStockByBatchRequest> captor = ArgumentCaptor.forClass(IssueStockByBatchRequest.class);
        verify(stockService).issueByBatch(captor.capture(), org.mockito.Mockito.eq("WZ-20260512120000-20"));
        assertEquals("5900000000001", captor.getValue().barcode());
        assertEquals("B-20", captor.getValue().batchNo());
        assertEquals(5, captor.getValue().quantity());
        assertEquals("WZ:WZ-20260512120000", captor.getValue().reason());
        verify(stockService, never()).issue(any(IssueStockRequest.class));
    }

    @Test
    void completeWz_shouldUseFifoIssueWhenBatchNoIsMissing() {
        WarehouseDocument document = document(WarehouseDocumentType.WZ, WarehouseDocumentStatus.DRAFT);
        WarehouseDocumentItem item = item(product(1L, "5900000000001"), 5);
        document.addItem(item);

        when(documentRepository.findById(1L)).thenReturn(Optional.of(document));

        warehouseDocumentService.complete(1L);

        ArgumentCaptor<IssueStockRequest> captor = ArgumentCaptor.forClass(IssueStockRequest.class);
        verify(stockService).issue(captor.capture());
        assertEquals(1L, captor.getValue().productId());
        assertEquals(5, captor.getValue().quantity());
        assertEquals("WZ:WZ-20260512120000", captor.getValue().reason());
        verify(stockService, never()).issueByBatch(any(IssueStockByBatchRequest.class), any());
    }

    @Test
    void completeMm_shouldMoveStockEntryToTargetLocation() {
        WarehouseDocument document = document(WarehouseDocumentType.MM, WarehouseDocumentStatus.DRAFT);
        document.setTargetLocation(location(30L, "B-01-01"));
        StockEntry entry = stockEntry(200L, product(1L, "5900000000001"));
        WarehouseDocumentItem item = item(entry.getProduct(), 1);
        item.setStockEntry(entry);
        document.addItem(item);

        when(documentRepository.findById(1L)).thenReturn(Optional.of(document));

        warehouseDocumentService.complete(1L);

        ArgumentCaptor<MoveStockEntryLocationRequest> captor = ArgumentCaptor.forClass(MoveStockEntryLocationRequest.class);
        verify(stockService).moveEntry(org.mockito.Mockito.eq(200L), captor.capture());
        assertEquals(30L, captor.getValue().locationId());
        assertEquals("MM:MM-20260512120000", captor.getValue().reason());
    }

    @Test
    void completeMm_shouldRejectItemWithoutStockEntry() {
        WarehouseDocument document = document(WarehouseDocumentType.MM, WarehouseDocumentStatus.DRAFT);
        document.setTargetLocation(location(30L, "B-01-01"));
        document.addItem(item(product(1L, "5900000000001"), 1));

        when(documentRepository.findById(1L)).thenReturn(Optional.of(document));

        assertThrows(BadRequestException.class, () -> warehouseDocumentService.complete(1L));
        verify(stockService, never()).moveEntry(any(), any());
    }

    @Test
    void complete_shouldRejectNonDraftDocument() {
        WarehouseDocument document = document(WarehouseDocumentType.PZ, WarehouseDocumentStatus.COMPLETED);
        when(documentRepository.findById(1L)).thenReturn(Optional.of(document));

        assertThrows(ConflictException.class, () -> warehouseDocumentService.complete(1L));
    }

    @Test
    void cancel_shouldRejectCompletedDocument() {
        WarehouseDocument document = document(WarehouseDocumentType.PZ, WarehouseDocumentStatus.COMPLETED);
        when(documentRepository.findById(1L)).thenReturn(Optional.of(document));

        assertThrows(ConflictException.class, () -> warehouseDocumentService.cancel(1L));
    }

    @Test
    void cancel_shouldMarkDraftAsCancelled() {
        WarehouseDocument document = document(WarehouseDocumentType.PZ, WarehouseDocumentStatus.DRAFT);
        when(documentRepository.findById(1L)).thenReturn(Optional.of(document));

        WarehouseDocumentResponse result = warehouseDocumentService.cancel(1L);

        assertEquals(WarehouseDocumentStatus.CANCELLED, result.status());
    }

    private WarehouseDocument document(WarehouseDocumentType type, WarehouseDocumentStatus status) {
        WarehouseDocument document = new WarehouseDocument();
        document.setId(1L);
        document.setDocumentNo(type + "-20260512120000");
        document.setType(type);
        document.setStatus(status);
        document.setIssuedAt(LocalDateTime.of(2026, 5, 12, 12, 0));
        document.setCounterparty("Dostawca ABC");
        return document;
    }

    private WarehouseDocumentItem item(Product product, int quantity) {
        WarehouseDocumentItem item = new WarehouseDocumentItem();
        item.setId(10L);
        item.setProduct(product);
        item.setBarcode(product.getBarcode());
        item.setQuantity(quantity);
        return item;
    }

    private Product product(Long id, String barcode) {
        Category category = new Category();
        category.setId(1L);
        category.setCode("NAB");
        category.setName("Nabial");

        Product product = new Product();
        product.setId(id);
        product.setName("Mleko");
        product.setCategory(category);
        product.setUnit(UnitType.SZT);
        product.setBarcode(barcode);
        product.setActive(true);
        return product;
    }

    private WarehouseLocation location(Long id, String code) {
        WarehouseLocation location = new WarehouseLocation();
        location.setId(id);
        location.setCode(code);
        location.setName("Location " + code);
        location.setActive(true);
        return location;
    }

    private StockEntry stockEntry(Long id, Product product) {
        StockEntry entry = new StockEntry();
        entry.setId(id);
        entry.setProduct(product);
        entry.setBatchNo("B-" + id);
        entry.setQuantityInitial(10);
        entry.setQuantityCurrent(10);
        entry.setQuantityReserved(0);
        entry.setExpiryDate(LocalDate.of(2026, 6, 1));
        entry.setReceivedDate(LocalDate.of(2026, 5, 12));
        entry.setPurchasePrice(new BigDecimal("3.50"));
        return entry;
    }

    private StockEntryResponse stockEntryResponse(Long id, Product product) {
        return new StockEntryResponse(
                id,
                product.getId(),
                product.getName(),
                "B-1",
                12,
                12,
                0,
                12,
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 5, 12),
                "Dostawca ABC",
                null,
                null,
                null,
                null,
                BatchStatus.ACTIVE,
                new BigDecimal("3.50"),
                LocalDateTime.of(2026, 5, 12, 12, 0)
        );
    }
}