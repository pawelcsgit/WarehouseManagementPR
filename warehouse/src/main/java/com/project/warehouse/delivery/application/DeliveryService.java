package com.project.warehouse.delivery.application;

import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.catalog.supplier.application.SupplierResolverService;
import com.project.warehouse.catalog.supplier.domain.Supplier;
import com.project.warehouse.delivery.domain.Delivery;
import com.project.warehouse.delivery.domain.DeliveryItem;
import com.project.warehouse.delivery.domain.DeliveryStatus;
import com.project.warehouse.delivery.dto.CreateDeliveryItemRequest;
import com.project.warehouse.delivery.dto.CreateDeliveryRequest;
import com.project.warehouse.delivery.dto.DeliveryItemResponse;
import com.project.warehouse.delivery.dto.DeliveryResponse;
import com.project.warehouse.delivery.infrastructure.DeliveryRepository;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.shared.idempotency.application.IdempotencyService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class DeliveryService {

    private static final DateTimeFormatter DELIVERY_NO_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final DeliveryRepository deliveryRepository;
    private final SupplierResolverService supplierResolverService;
    private final ProductRepository productRepository;
    private final TimeService timeService;
    private final IdempotencyService idempotencyService;

    public DeliveryService(DeliveryRepository deliveryRepository,
                           SupplierResolverService supplierResolverService,
                           ProductRepository productRepository,
                           TimeService timeService,
                           IdempotencyService idempotencyService) {
        this.deliveryRepository = deliveryRepository;
        this.supplierResolverService = supplierResolverService;
        this.productRepository = productRepository;
        this.timeService = timeService;
        this.idempotencyService = idempotencyService;
    }

    public Page<DeliveryResponse> getAll(Pageable pageable) {
        return deliveryRepository.findAll(pageable).map(this::toResponse);
    }

    public DeliveryResponse getById(Long id) {
        Delivery delivery = deliveryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery not found: " + id));
        return toResponse(delivery);
    }

    @Transactional
    public DeliveryResponse create(CreateDeliveryRequest request) {
        return createDelivery(request);
    }

    @Transactional
    public DeliveryResponse create(CreateDeliveryRequest request, String idempotencyKey) {
        return idempotencyService.executeRequired(
                "DELIVERY_CREATE",
                idempotencyKey,
                request,
                DeliveryResponse.class,
                () -> createDelivery(request)
        );
    }

    private DeliveryResponse createDelivery(CreateDeliveryRequest request) {
        String deliveryNo = normalizeDeliveryNo(request.deliveryNo());
        if (deliveryRepository.existsByDeliveryNo(deliveryNo)) {
            throw new ConflictException("Delivery already exists: " + deliveryNo);
        }

        Supplier supplier = supplierResolverService.resolveRequired(
                request.supplierId(),
                request.supplierName(),
                request.supplierTaxId(),
                request.supplierEmail(),
                request.supplierPhone()
        );

        Delivery delivery = new Delivery();
        delivery.setDeliveryNo(deliveryNo);
        delivery.setExternalDocumentNo(blankToNull(request.externalDocumentNo()));
        delivery.setSupplier(supplier);
        delivery.setSupplierName(resolveSupplierName(request, supplier));
        delivery.setSupplierTaxId(resolveSupplierTaxId(request, supplier));
        delivery.setSupplierEmail(resolveSupplierEmail(request, supplier));
        delivery.setSupplierPhone(resolveSupplierPhone(request, supplier));
        delivery.setReceivedDate(request.receivedDate() == null ? timeService.nowDate() : request.receivedDate());
        delivery.setStatus(DeliveryStatus.REGISTERED);
        delivery.setNotes(blankToNull(request.notes()));

        request.items().forEach(itemRequest -> delivery.addItem(toItem(itemRequest)));

        return toResponse(deliveryRepository.save(delivery));
    }

    private DeliveryItem toItem(CreateDeliveryItemRequest request) {
        String productName = request.productName().trim();
        Product product = productRepository.findFirstByNameIgnoreCaseOrderByIdAsc(productName).orElse(null);

        DeliveryItem item = new DeliveryItem();
        item.setProduct(product);
        item.setProductName(productName);
        item.setBarcode(product == null ? blankToNull(request.barcode()) : product.getBarcode());
        item.setBatchNo(request.batchNo().trim());
        item.setQuantity(request.quantity());
        item.setExpiryDate(request.expiryDate());
        item.setPurchasePrice(request.purchasePrice());
        return item;
    }

    private String resolveSupplierName(CreateDeliveryRequest request, Supplier supplier) {
        if (request.supplierName() != null && !request.supplierName().isBlank()) {
            return request.supplierName().trim();
        }
        return supplier.getName();
    }

    private String resolveSupplierTaxId(CreateDeliveryRequest request, Supplier supplier) {
        String value = blankToNull(request.supplierTaxId());
        return value == null ? supplier.getTaxId() : value;
    }

    private String resolveSupplierEmail(CreateDeliveryRequest request, Supplier supplier) {
        String value = blankToNull(request.supplierEmail());
        return value == null ? supplier.getEmail() : value;
    }

    private String resolveSupplierPhone(CreateDeliveryRequest request, Supplier supplier) {
        String value = blankToNull(request.supplierPhone());
        return value == null ? supplier.getPhone() : value;
    }

    private String normalizeDeliveryNo(String deliveryNo) {
        if (deliveryNo != null && !deliveryNo.isBlank()) {
            return deliveryNo.trim();
        }
        String generated;
        do {
            String datePart = timeService.nowDate().format(DELIVERY_NO_DATE_FORMAT);
            String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            generated = "DEL-" + datePart + "-" + suffix;
        } while (deliveryRepository.existsByDeliveryNo(generated));
        return generated;
    }

    private DeliveryResponse toResponse(Delivery delivery) {
        Long supplierId = delivery.getSupplier() == null ? null : delivery.getSupplier().getId();
        return new DeliveryResponse(
                delivery.getId(),
                delivery.getDeliveryNo(),
                delivery.getExternalDocumentNo(),
                supplierId,
                delivery.getSupplierName(),
                delivery.getSupplierTaxId(),
                delivery.getSupplierEmail(),
                delivery.getSupplierPhone(),
                delivery.getReceivedDate(),
                delivery.getStatus(),
                delivery.getNotes(),
                delivery.getItems().stream().map(this::toItemResponse).toList(),
                delivery.getCreatedAt()
        );
    }

    private DeliveryItemResponse toItemResponse(DeliveryItem item) {
        Long productId = item.getProduct() == null ? null : item.getProduct().getId();
        return new DeliveryItemResponse(
                item.getId(),
                productId,
                item.getProductName(),
                item.getBarcode(),
                item.getBatchNo(),
                item.getQuantity(),
                item.getExpiryDate(),
                item.getPurchasePrice()
        );
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
