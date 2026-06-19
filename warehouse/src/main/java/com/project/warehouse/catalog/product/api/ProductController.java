package com.project.warehouse.catalog.product.api;

import com.project.warehouse.catalog.product.application.ProductService;
import com.project.warehouse.catalog.product.dto.CreateProductRequest;
import com.project.warehouse.catalog.product.dto.ProductResponse;
import com.project.warehouse.stock.dto.StockEntryResponse;
import org.springdoc.core.annotations.ParameterObject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.SortDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/products")
@Validated
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @PreAuthorize(SecurityExpressions.AUTHENTICATED)
    public Page<ProductResponse> getAll(@ParameterObject @PageableDefault(size = 10, sort = "name") Pageable pageable) {
        return productService.getAll(pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityExpressions.AUTHENTICATED)
    public ProductResponse getById(@PathVariable Long id) {
        return productService.getById(id);
    }

    @GetMapping("/barcode/{barcode}")
    @PreAuthorize(SecurityExpressions.AUTHENTICATED)
    public ProductResponse getByBarcode(@PathVariable @Pattern(regexp = "\\d{13}") String barcode) {
        return productService.getByBarcode(barcode);
    }

    @PostMapping
    @PreAuthorize(SecurityExpressions.MANAGER)
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.create(request));
    }

    @GetMapping("/{id}/stock")
    @PreAuthorize(SecurityExpressions.SPECIALIST)
    public Page<StockEntryResponse> getStockByProduct(
            @PathVariable Long id,
            @ParameterObject
            @PageableDefault(size = 10)
            @SortDefault.SortDefaults({
                    @SortDefault(sort = "expiryDate", direction = Sort.Direction.ASC),
                    @SortDefault(sort = "receivedDate", direction = Sort.Direction.ASC),
                    @SortDefault(sort = "id", direction = Sort.Direction.ASC)
            }) Pageable pageable) {
        return productService.getStockByProduct(id, pageable);
    }
}
