package com.project.warehouse.service;

import com.project.warehouse.catalog.product.application.ProductService;
import com.project.warehouse.catalog.product.dto.CreateProductRequest;
import com.project.warehouse.catalog.product.dto.ProductResponse;
import com.project.warehouse.stock.dto.StockEntryResponse;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.catalog.category.domain.Category;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.catalog.product.domain.UnitType;
import com.project.warehouse.catalog.category.infrastructure.CategoryRepository;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.location.infrastructure.WarehouseLocationRepository;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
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
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private StockEntryRepository stockEntryRepository;

    @Mock
    private WarehouseLocationRepository locationRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void create_shouldThrowWhenBarcodeExists() {
        CreateProductRequest request = new CreateProductRequest("Mleko", 1L, UnitType.SZT, "5900000000001", 5, true, null, null, null);
        when(productRepository.existsByBarcode("5900000000001")).thenReturn(true);

        assertThrows(ConflictException.class, () -> productService.create(request));
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void create_shouldThrowWhenCategoryNotFound() {
        CreateProductRequest request = new CreateProductRequest("Mleko", 1L, UnitType.SZT, "5900000000001", 5, true, null, null, null);
        when(productRepository.existsByBarcode("5900000000001")).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> productService.create(request));
    }

    @Test
    void create_shouldSaveAndReturnResponse() {
        Category category = category(1L, "Nabial", "NAB");
        CreateProductRequest request = new CreateProductRequest("Mleko", 1L, UnitType.SZT, "5900000000001", 5, true, null, null, null);

        when(productRepository.existsByBarcode("5900000000001")).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product p = invocation.getArgument(0);
            p.setId(11L);
            p.setCreatedAt(LocalDateTime.of(2026, 5, 11, 12, 0));
            return p;
        });

        ProductResponse result = productService.create(request);

        assertEquals(11L, result.id());
        assertEquals("Mleko", result.name());
        assertEquals(1L, result.categoryId());
        assertEquals("Nabial", result.categoryName());
        assertEquals("5900000000001", result.barcode());
    }

    @Test
    void getStockByProduct_shouldThrowWhenProductMissing() {
        when(productRepository.existsById(9L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> productService.getStockByProduct(9L));
    }

    @Test
    void getStockByProduct_shouldReturnMappedEntries() {
        when(productRepository.existsById(1L)).thenReturn(true);
        when(stockEntryRepository.findByProductIdOrderByExpiryDateAscReceivedDateAscIdAsc(1L))
                .thenReturn(List.of(stockEntry(1L), stockEntry(2L)));

        List<StockEntryResponse> result = productService.getStockByProduct(1L);

        assertEquals(2, result.size());
        assertEquals(1L, result.get(0).id());
        assertEquals("Mleko", result.get(0).productName());
    }

    private Category category(Long id, String name, String code) {
        Category c = new Category();
        c.setId(id);
        c.setName(name);
        c.setCode(code);
        return c;
    }

    private StockEntry stockEntry(Long id) {
        Category c = category(1L, "Nabial", "NAB");
        Product p = new Product();
        p.setId(1L);
        p.setName("Mleko");
        p.setCategory(c);

        StockEntry se = new StockEntry();
        se.setId(id);
        se.setProduct(p);
        se.setBatchNo("B-" + id);
        se.setQuantityInitial(10);
        se.setQuantityCurrent(5);
        se.setExpiryDate(LocalDate.now().plusDays(7));
        se.setReceivedDate(LocalDate.now().minusDays(1));
        se.setPurchasePrice(new BigDecimal("3.50"));
        se.setCreatedAt(LocalDateTime.now());
        return se;
    }
}

