package com.project.warehouse.catalog.product.application;

import com.project.warehouse.catalog.category.domain.Category;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.catalog.product.dto.CreateProductRequest;
import com.project.warehouse.catalog.product.dto.ProductResponse;
import com.project.warehouse.stock.dto.StockEntryResponse;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.catalog.product.mapper.ProductMapper;
import com.project.warehouse.stock.mapper.StockEntryMapper;
import com.project.warehouse.catalog.category.infrastructure.CategoryRepository;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final StockEntryRepository stockEntryRepository;

    public ProductService(ProductRepository productRepository,
                          CategoryRepository categoryRepository,
                          StockEntryRepository stockEntryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.stockEntryRepository = stockEntryRepository;
    }

    public List<ProductResponse> getAll() {
        List<Product> products = productRepository.findAll().stream()
                .sorted(Comparator.comparing(Product::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        Map<Long, StockTotals> totals = stockTotalsFor(products);
        return products.stream()
                .map(product -> toResponse(product, totals))
                .toList();
    }

    public Page<ProductResponse> getAll(Pageable pageable) {
        Page<Product> products = productRepository.findAll(pageable);
        Map<Long, StockTotals> totals = stockTotalsFor(products.getContent());
        return products.map(product -> toResponse(product, totals));
    }

    public ProductResponse getById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
        return toResponse(product, stockTotalsFor(List.of(product)));
    }

    public ProductResponse getByBarcode(String barcode) {
        Product product = productRepository.findByBarcode(barcode)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found for barcode: " + barcode));
        return toResponse(product, stockTotalsFor(List.of(product)));
    }

    @Transactional
    public ProductResponse create(CreateProductRequest request) {
        if (productRepository.existsByBarcode(request.barcode())) {
            throw new ConflictException("Barcode already exists: " + request.barcode());
        }

        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + request.categoryId()));

        Product saved = productRepository.save(ProductMapper.toEntity(request, category));
        return ProductMapper.toResponse(saved);
    }

    private Map<Long, StockTotals> stockTotalsFor(List<Product> products) {
        List<Long> productIds = products.stream()
                .map(Product::getId)
                .filter(Objects::nonNull)
                .toList();
        Map<Long, StockTotals> totals = new HashMap<>();
        if (productIds.isEmpty()) {
            return totals;
        }

        for (Object[] row : stockEntryRepository.sumQuantitiesByProductIds(productIds)) {
            Long productId = (Long) row[0];
            int quantityCurrent = toInt(row[1]);
            int quantityReserved = toInt(row[2]);
            int quantityAvailable = Math.max(0, toInt(row[3]));
            totals.put(productId, new StockTotals(quantityCurrent, quantityReserved, quantityAvailable));
        }
        return totals;
    }

    private ProductResponse toResponse(Product product, Map<Long, StockTotals> totalsByProductId) {
        StockTotals totals = totalsByProductId.getOrDefault(product.getId(), StockTotals.ZERO);
        return ProductMapper.toResponse(
                product,
                totals.quantityCurrent(),
                totals.quantityReserved(),
                totals.quantityAvailable()
        );
    }

    private int toInt(Object value) {
        if (value == null) {
            return 0;
        }
        return ((Number) value).intValue();
    }

    private record StockTotals(int quantityCurrent, int quantityReserved, int quantityAvailable) {
        private static final StockTotals ZERO = new StockTotals(0, 0, 0);
    }

    public List<StockEntryResponse> getStockByProduct(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product not found: " + productId);
        }

        return stockEntryRepository.findByProductIdOrderByExpiryDateAscReceivedDateAscIdAsc(productId).stream()
                .map(StockEntryMapper::toResponse)
                .toList();
    }

    public Page<StockEntryResponse> getStockByProduct(Long productId, Pageable pageable) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product not found: " + productId);
        }

        return stockEntryRepository.findByProductId(productId, pageable)
                .map(StockEntryMapper::toResponse);
    }
}
