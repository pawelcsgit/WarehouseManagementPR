package com.project.warehouse.service;

import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.quality.application.QualityInspectionService;
import com.project.warehouse.quality.dto.QualityInspectionDecisionRequest;
import com.project.warehouse.quality.dto.QualityInspectionResponse;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.stock.domain.BatchStatus;
import com.project.warehouse.catalog.category.domain.Category;
import com.project.warehouse.returns.domain.CustomerReturn;
import com.project.warehouse.returns.domain.CustomerReturnQuality;
import com.project.warehouse.stock.domain.MovementType;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.quality.domain.QualityInspection;
import com.project.warehouse.quality.domain.QualityInspectionStatus;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.stock.domain.StockMovement;
import com.project.warehouse.catalog.product.domain.UnitType;
import com.project.warehouse.returns.infrastructure.CustomerReturnRepository;
import com.project.warehouse.quality.infrastructure.QualityInspectionRepository;
import com.project.warehouse.stock.infrastructure.StockMovementRepository;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QualityInspectionServiceTest {

    @Mock
    private QualityInspectionRepository qualityInspectionRepository;

    @Mock
    private CustomerReturnRepository customerReturnRepository;

    @Mock
    private StockMovementRepository stockMovementRepository;

    @Mock
    private TimeService timeService;

    @InjectMocks
    private QualityInspectionService qualityInspectionService;

    @Test
    void createForReturn_shouldCreatePendingInspection() {
        Product product = product(1L, "Mleko 3.2%");
        StockEntry entry = stockEntry(10L, product, 5, 0, BatchStatus.QUARANTINE);
        CustomerReturn customerReturn = customerReturn(20L, "RET-1", product, entry, CustomerReturnQuality.DAMAGED, 2);

        when(customerReturnRepository.findById(20L)).thenReturn(Optional.of(customerReturn));
        when(qualityInspectionRepository.findByCustomerReturnId(20L)).thenReturn(Optional.empty());
        when(qualityInspectionRepository.save(any(QualityInspection.class))).thenAnswer(invocation -> {
            QualityInspection inspection = invocation.getArgument(0);
            inspection.setId(30L);
            return inspection;
        });

        QualityInspectionResponse response = qualityInspectionService.createForReturn(20L);

        assertEquals(30L, response.id());
        assertEquals(QualityInspectionStatus.PENDING, response.status());
        assertEquals("RET-1", response.returnNo());
        assertEquals("Mleko 3.2%", response.productName());
    }

    @Test
    void approve_shouldRestoreBatchToActive() {
        Product product = product(1L, "Mleko 3.2%");
        StockEntry entry = stockEntry(10L, product, 5, 0, BatchStatus.QUARANTINE);
        QualityInspection inspection = inspection(30L, QualityInspectionStatus.PENDING,
                customerReturn(20L, "RET-1", product, entry, CustomerReturnQuality.DAMAGED, 2), entry);

        when(qualityInspectionRepository.findById(30L)).thenReturn(Optional.of(inspection));
        when(timeService.nowDateTime()).thenReturn(LocalDateTime.of(2026, 5, 24, 12, 0));

        QualityInspectionResponse response = qualityInspectionService.approve(
                30L,
                new QualityInspectionDecisionRequest("towar poprawny", "admin")
        );

        assertEquals(QualityInspectionStatus.APPROVED, response.status());
        assertEquals(BatchStatus.ACTIVE, entry.getStatus());
        assertEquals("towar poprawny", inspection.getNotes());
        assertEquals("admin", inspection.getDecisionBy());
        assertNotNull(inspection.getDecisionAt());
    }

    @Test
    void reject_shouldBlockBatch() {
        Product product = product(1L, "Ser zolty");
        StockEntry entry = stockEntry(10L, product, 5, 0, BatchStatus.QUARANTINE);
        QualityInspection inspection = inspection(30L, QualityInspectionStatus.PENDING,
                customerReturn(20L, "RET-1", product, entry, CustomerReturnQuality.DAMAGED, 2), entry);

        when(qualityInspectionRepository.findById(30L)).thenReturn(Optional.of(inspection));
        when(timeService.nowDateTime()).thenReturn(LocalDateTime.of(2026, 5, 24, 12, 0));

        QualityInspectionResponse response = qualityInspectionService.reject(
                30L,
                new QualityInspectionDecisionRequest("uszkodzone opakowanie", "admin")
        );

        assertEquals(QualityInspectionStatus.REJECTED, response.status());
        assertEquals(BatchStatus.BLOCKED, entry.getStatus());
        assertEquals("uszkodzone opakowanie", inspection.getNotes());
    }

    @Test
    void dispose_shouldZeroStockAndCreateDisposalMovement() {
        Product product = product(1L, "Jogurt");
        StockEntry entry = stockEntry(10L, product, 5, 0, BatchStatus.QUARANTINE);
        QualityInspection inspection = inspection(30L, QualityInspectionStatus.PENDING,
                customerReturn(20L, "RET-1", product, entry, CustomerReturnQuality.EXPIRED, 5), entry);

        when(qualityInspectionRepository.findById(30L)).thenReturn(Optional.of(inspection));
        when(timeService.nowDateTime()).thenReturn(LocalDateTime.of(2026, 5, 24, 12, 0));

        QualityInspectionResponse response = qualityInspectionService.dispose(
                30L,
                new QualityInspectionDecisionRequest("przeterminowane", "admin")
        );

        assertEquals(QualityInspectionStatus.DISPOSED, response.status());
        assertEquals(0, entry.getQuantityCurrent());
        assertEquals(0, entry.getQuantityReserved());
        assertEquals(BatchStatus.DISPOSED, entry.getStatus());

        ArgumentCaptor<StockMovement> movementCaptor = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository).save(movementCaptor.capture());
        StockMovement movement = movementCaptor.getValue();
        assertEquals(MovementType.DISPOSAL, movement.getMovementType());
        assertEquals(5, movement.getQuantity());
        assertEquals("QUALITY_DISPOSAL:RET-1", movement.getReason());
        assertEquals(product, movement.getProduct());
        assertEquals(entry, movement.getStockEntry());
    }

    @Test
    void dispose_shouldRejectReservedStock() {
        Product product = product(1L, "Jogurt");
        StockEntry entry = stockEntry(10L, product, 5, 2, BatchStatus.QUARANTINE);
        QualityInspection inspection = inspection(30L, QualityInspectionStatus.PENDING,
                customerReturn(20L, "RET-1", product, entry, CustomerReturnQuality.EXPIRED, 5), entry);

        when(qualityInspectionRepository.findById(30L)).thenReturn(Optional.of(inspection));

        assertThrows(ConflictException.class, () -> qualityInspectionService.dispose(
                30L,
                new QualityInspectionDecisionRequest("przeterminowane", "admin")
        ));
        verify(stockMovementRepository, never()).save(any(StockMovement.class));
    }

    @Test
    void approve_shouldRejectAlreadyDecidedInspection() {
        Product product = product(1L, "Mleko");
        StockEntry entry = stockEntry(10L, product, 5, 0, BatchStatus.ACTIVE);
        QualityInspection inspection = inspection(30L, QualityInspectionStatus.APPROVED,
                customerReturn(20L, "RET-1", product, entry, CustomerReturnQuality.DAMAGED, 2), entry);

        when(qualityInspectionRepository.findById(30L)).thenReturn(Optional.of(inspection));

        assertThrows(ConflictException.class, () -> qualityInspectionService.approve(
                30L,
                new QualityInspectionDecisionRequest("ponownie", "admin")
        ));
    }

    private QualityInspection inspection(Long id,
                                         QualityInspectionStatus status,
                                         CustomerReturn customerReturn,
                                         StockEntry entry) {
        QualityInspection inspection = new QualityInspection();
        inspection.setId(id);
        inspection.setStatus(status);
        inspection.setCustomerReturn(customerReturn);
        inspection.setStockEntry(entry);
        return inspection;
    }

    private CustomerReturn customerReturn(Long id,
                                          String returnNo,
                                          Product product,
                                          StockEntry entry,
                                          CustomerReturnQuality quality,
                                          int quantity) {
        CustomerReturn customerReturn = new CustomerReturn();
        customerReturn.setId(id);
        customerReturn.setReturnNo(returnNo);
        customerReturn.setProduct(product);
        customerReturn.setStockEntry(entry);
        customerReturn.setQuality(quality);
        customerReturn.setQuantity(quantity);
        customerReturn.setReturnedAt(LocalDateTime.of(2026, 5, 24, 11, 0));
        return customerReturn;
    }

    private StockEntry stockEntry(Long id, Product product, int current, int reserved, BatchStatus status) {
        StockEntry entry = new StockEntry();
        entry.setId(id);
        entry.setProduct(product);
        entry.setBatchNo("B-" + id);
        entry.setQuantityInitial(current);
        entry.setQuantityCurrent(current);
        entry.setQuantityReserved(reserved);
        entry.setExpiryDate(LocalDate.of(2026, 6, 10));
        entry.setReceivedDate(LocalDate.of(2026, 5, 20));
        entry.setPurchasePrice(new BigDecimal("3.50"));
        entry.setStatus(status);
        return entry;
    }

    private Product product(Long id, String name) {
        Category category = new Category();
        category.setId(1L);
        category.setName("Nabial");
        category.setCode("NAB");

        Product product = new Product();
        product.setId(id);
        product.setName(name);
        product.setBarcode("59000000000" + id);
        product.setCategory(category);
        product.setUnit(UnitType.SZT);
        product.setMinStockLevel(1);
        product.setActive(true);
        return product;
    }
}