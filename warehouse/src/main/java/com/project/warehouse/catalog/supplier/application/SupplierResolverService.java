package com.project.warehouse.catalog.supplier.application;

import com.project.warehouse.catalog.supplier.domain.Supplier;
import com.project.warehouse.catalog.supplier.infrastructure.SupplierRepository;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SupplierResolverService {

    private final SupplierRepository supplierRepository;

    public SupplierResolverService(SupplierRepository supplierRepository) {
        this.supplierRepository = supplierRepository;
    }

    @Transactional
    public Supplier resolveRequired(Long supplierId,
                                    String supplierName,
                                    String taxId,
                                    String email,
                                    String phone) {
        if (supplierId != null) {
            Supplier supplier = supplierRepository.findById(supplierId)
                    .orElseThrow(() -> new ResourceNotFoundException("Supplier not found: " + supplierId));
            return enrichSupplier(supplier, supplierName, taxId, email, phone);
        }

        String normalizedName = blankToNull(supplierName);
        if (normalizedName == null) {
            throw new BadRequestException("Supplier id or supplier name is required");
        }

        return resolveByNameOrTaxId(normalizedName, taxId, email, phone);
    }

    @Transactional
    public Supplier findOrCreateByName(String supplierName) {
        String normalizedName = blankToNull(supplierName);
        if (normalizedName == null) {
            return null;
        }
        return resolveByNameOrTaxId(normalizedName, null, null, null);
    }

    private Supplier resolveByNameOrTaxId(String supplierName, String taxId, String email, String phone) {
        String normalizedTaxId = blankToNull(taxId);
        if (normalizedTaxId != null) {
            return supplierRepository.findByTaxId(normalizedTaxId)
                    .map(existing -> enrichSupplier(existing, supplierName, normalizedTaxId, email, phone))
                    .orElseGet(() -> createSupplier(supplierName, normalizedTaxId, email, phone));
        }

        return supplierRepository.findByNameIgnoreCase(supplierName)
                .map(existing -> enrichSupplier(existing, supplierName, null, email, phone))
                .orElseGet(() -> createSupplier(supplierName, null, email, phone));
    }

    private Supplier createSupplier(String supplierName, String taxId, String email, String phone) {
        Supplier supplier = new Supplier();
        supplier.setName(supplierName);
        supplier.setTaxId(blankToNull(taxId));
        supplier.setEmail(blankToNull(email));
        supplier.setPhone(blankToNull(phone));
        supplier.setActive(true);
        return supplierRepository.save(supplier);
    }

    private Supplier enrichSupplier(Supplier supplier, String supplierName, String taxId, String email, String phone) {
        if (supplier.getName() == null || supplier.getName().isBlank()) {
            supplier.setName(blankToNull(supplierName));
        }
        if (supplier.getTaxId() == null) {
            supplier.setTaxId(blankToNull(taxId));
        }
        if (supplier.getEmail() == null) {
            supplier.setEmail(blankToNull(email));
        }
        if (supplier.getPhone() == null) {
            supplier.setPhone(blankToNull(phone));
        }
        return supplier;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
