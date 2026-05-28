package com.project.warehouse.catalog.supplier.application;

import com.project.warehouse.catalog.supplier.dto.CreateSupplierRequest;
import com.project.warehouse.stock.dto.StockEntryResponse;
import com.project.warehouse.catalog.supplier.dto.SupplierResponse;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.stock.mapper.StockEntryMapper;
import com.project.warehouse.catalog.supplier.domain.Supplier;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import com.project.warehouse.catalog.supplier.infrastructure.SupplierRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final StockEntryRepository stockEntryRepository;

    public SupplierService(SupplierRepository supplierRepository, StockEntryRepository stockEntryRepository) {
        this.supplierRepository = supplierRepository;
        this.stockEntryRepository = stockEntryRepository;
    }

    public Page<SupplierResponse> getAll(Pageable pageable) {
        return supplierRepository.findAll(pageable).map(this::toResponse);
    }

    @Transactional
    public SupplierResponse create(CreateSupplierRequest request) {
        String name = request.name().trim();
        if (supplierRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Supplier already exists: " + name);
        }
        Supplier supplier = new Supplier();
        supplier.setName(name);
        supplier.setTaxId(blankToNull(request.taxId()));
        supplier.setEmail(blankToNull(request.email()));
        supplier.setPhone(blankToNull(request.phone()));
        supplier.setActive(request.active() == null || request.active());
        return toResponse(supplierRepository.save(supplier));
    }

    public Page<StockEntryResponse> getDeliveries(Long supplierId, Pageable pageable) {
        return stockEntryRepository.findBySupplierEntityId(supplierId, pageable).map(StockEntryMapper::toResponse);
    }

    Supplier findOrCreateByName(String name) {
        String normalized = blankToNull(name);
        if (normalized == null) {
            return null;
        }
        return supplierRepository.findByNameIgnoreCase(normalized)
                .orElseGet(() -> {
                    Supplier supplier = new Supplier();
                    supplier.setName(normalized);
                    supplier.setActive(true);
                    return supplierRepository.save(supplier);
                });
    }

    private SupplierResponse toResponse(Supplier supplier) {
        return new SupplierResponse(
                supplier.getId(),
                supplier.getName(),
                supplier.getTaxId(),
                supplier.getEmail(),
                supplier.getPhone(),
                supplier.getActive(),
                supplier.getCreatedAt()
        );
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}