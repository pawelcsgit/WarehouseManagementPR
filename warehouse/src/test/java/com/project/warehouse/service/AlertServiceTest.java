package com.project.warehouse.service;

import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.alert.application.AlertService;
import com.project.warehouse.alert.domain.Alert;
import com.project.warehouse.alert.domain.AlertAcknowledgementHistory;
import com.project.warehouse.alert.domain.AlertType;
import com.project.warehouse.catalog.category.domain.Category;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.alert.dto.AlertResponse;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.alert.infrastructure.AlertAcknowledgementHistoryRepository;
import com.project.warehouse.alert.infrastructure.AlertRepository;
import com.project.warehouse.stock.domain.StockEntry;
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
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.any;

@ExtendWith(MockitoExtension.class)
class AlertServiceTest {

    @Mock
    private AlertRepository alertRepository;

    @Mock
    private AlertAcknowledgementHistoryRepository acknowledgementHistoryRepository;

    @Mock
    private TimeService timeService;

    @InjectMocks
    private AlertService alertService;

    @Test
    void getActiveAlerts_shouldSortExpiredFirst() {
        Alert expiring = alert(1L, AlertType.EXPIRING_SOON, LocalDate.now().plusDays(3), false);
        Alert expired = alert(2L, AlertType.EXPIRED, LocalDate.now().minusDays(1), false);
        when(alertRepository.findByAcknowledgedFalseOrderByCreatedAtDesc()).thenReturn(List.of(expiring, expired));

        List<AlertResponse> result = alertService.getActiveAlerts();

        assertEquals(2, result.size());
        assertEquals(AlertType.EXPIRED, result.get(0).alertType());
        assertEquals(AlertType.EXPIRING_SOON, result.get(1).alertType());
    }

    @Test
    void getActiveAlerts_shouldHandleLowStockWithoutStockEntry() {
        Alert lowStock = alertWithoutStockEntry(3L, AlertType.LOW_STOCK);
        Alert expired = alert(4L, AlertType.EXPIRED, LocalDate.now().minusDays(2), false);
        when(alertRepository.findByAcknowledgedFalseOrderByCreatedAtDesc()).thenReturn(List.of(lowStock, expired));

        List<AlertResponse> result = alertService.getActiveAlerts();

        assertEquals(2, result.size());
        assertEquals(AlertType.EXPIRED, result.get(0).alertType());
        assertEquals(AlertType.LOW_STOCK, result.get(1).alertType());
        assertNull(result.get(1).stockEntryId());
    }

    @Test
    void acknowledgeAlert_shouldThrowWhenMissing() {
        when(alertRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> alertService.acknowledgeAlert(99L, "admin"));
    }

    @Test
    void acknowledgeAlert_shouldThrowWhenAlreadyAcknowledged() {
        Alert alert = alert(1L, AlertType.EXPIRED, LocalDate.now().minusDays(1), true);
        when(alertRepository.findById(1L)).thenReturn(Optional.of(alert));

        assertThrows(BadRequestException.class, () -> alertService.acknowledgeAlert(1L, "admin"));
    }

    @Test
    void acknowledgeAlert_shouldSetAcknowledgementData() {
        Alert alert = alert(1L, AlertType.EXPIRING_SOON, LocalDate.now().plusDays(1), false);
        when(alertRepository.findById(1L)).thenReturn(Optional.of(alert));
        when(timeService.nowDateTime()).thenReturn(LocalDateTime.of(2026, 5, 12, 12, 0));

        AlertResponse response = alertService.acknowledgeAlert(1L, "admin");

        assertTrue(alert.getAcknowledged());
        assertEquals("admin", alert.getAcknowledgedBy());
        assertEquals(LocalDateTime.of(2026, 5, 12, 12, 0), alert.getAcknowledgedAt());
        assertTrue(response.acknowledged());
        verify(acknowledgementHistoryRepository).save(any(AlertAcknowledgementHistory.class));
    }

    private Alert alert(Long id, AlertType type, LocalDate expiryDate, boolean acknowledged) {
        Category category = new Category();
        category.setId(1L);
        category.setName("Nabial");
        category.setCode("NAB");

        Product product = new Product();
        product.setId(10L);
        product.setName("Mleko");
        product.setCategory(category);

        StockEntry stockEntry = new StockEntry();
        stockEntry.setId(100L + id);
        stockEntry.setProduct(product);
        stockEntry.setQuantityInitial(10);
        stockEntry.setQuantityCurrent(5);
        stockEntry.setExpiryDate(expiryDate);
        stockEntry.setReceivedDate(LocalDate.now().minusDays(2));
        stockEntry.setPurchasePrice(new BigDecimal("3.50"));

        Alert alert = new Alert();
        alert.setId(id);
        alert.setProduct(product);
        alert.setStockEntry(stockEntry);
        alert.setAlertType(type);
        alert.setCreatedAt(LocalDateTime.now());
        alert.setAcknowledged(acknowledged);
        return alert;
    }

    private Alert alertWithoutStockEntry(Long id, AlertType type) {
        Category category = new Category();
        category.setId(1L);
        category.setName("Nabial");
        category.setCode("NAB");

        Product product = new Product();
        product.setId(10L);
        product.setName("Mleko");
        product.setCategory(category);

        Alert alert = new Alert();
        alert.setId(id);
        alert.setProduct(product);
        alert.setStockEntry(null);
        alert.setAlertType(type);
        alert.setCreatedAt(LocalDateTime.now());
        alert.setAcknowledged(false);
        return alert;
    }
}
