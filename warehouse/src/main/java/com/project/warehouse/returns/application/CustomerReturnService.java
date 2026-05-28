package com.project.warehouse.returns.application;

import com.project.warehouse.returns.dto.CreateCustomerReturnRequest;
import com.project.warehouse.returns.dto.CustomerReturnResponse;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.quality.application.QualityInspectionService;
import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.stock.domain.BatchStatus;
import com.project.warehouse.orders.customer.domain.CustomerOrder;
import com.project.warehouse.returns.domain.CustomerReturn;
import com.project.warehouse.returns.domain.CustomerReturnQuality;
import com.project.warehouse.stock.domain.MovementType;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.stock.domain.StockMovement;
import com.project.warehouse.orders.customer.infrastructure.CustomerOrderRepository;
import com.project.warehouse.returns.infrastructure.CustomerReturnRepository;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import com.project.warehouse.stock.infrastructure.StockMovementRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class CustomerReturnService {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final CustomerReturnRepository returnRepository;
    private final CustomerOrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final StockEntryRepository stockEntryRepository;
    private final StockMovementRepository stockMovementRepository;
    private final TimeService timeService;
    private final QualityInspectionService qualityInspectionService;

    public CustomerReturnService(CustomerReturnRepository returnRepository,
                                 CustomerOrderRepository orderRepository,
                                 ProductRepository productRepository,
                                 StockEntryRepository stockEntryRepository,
                                 StockMovementRepository stockMovementRepository,
                                 TimeService timeService,
                                 QualityInspectionService qualityInspectionService) {
        this.returnRepository = returnRepository;
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.stockEntryRepository = stockEntryRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.timeService = timeService;
        this.qualityInspectionService = qualityInspectionService;
    }

    public Page<CustomerReturnResponse> getAll(Pageable pageable) {
        return returnRepository.findAll(pageable).map(this::toResponse);
    }

    public CustomerReturnResponse getById(Long id) {
        CustomerReturn customerReturn = returnRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Return not found: " + id));
        return toResponse(customerReturn);
    }

    @Transactional
    public CustomerReturnResponse create(CreateCustomerReturnRequest request) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + request.productId()));
        CustomerOrder order = request.orderId() == null ? null : orderRepository.findById(request.orderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + request.orderId()));
        StockEntry entry = resolveStockEntry(request, product);

        CustomerReturn customerReturn = new CustomerReturn();
        customerReturn.setReturnNo("RET-" + timeService.nowDateTime().format(FORMAT) + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        customerReturn.setOrder(order);
        customerReturn.setProduct(product);
        customerReturn.setStockEntry(entry);
        customerReturn.setQuantity(request.quantity());
        customerReturn.setQuality(request.quality());
        customerReturn.setReason(request.reason());
        customerReturn.setReturnedAt(timeService.nowDateTime());
        CustomerReturn saved = returnRepository.save(customerReturn);

        StockMovement movement = new StockMovement();
        movement.setProduct(product);
        movement.setStockEntry(entry);
        movement.setMovementType(MovementType.RETURN);
        movement.setQuantity(request.quantity());
        movement.setReason("RETURN:" + saved.getReturnNo());
        movement.setOperationId(UUID.randomUUID().toString());
        movement.setMovedAt(timeService.nowDateTime());
        stockMovementRepository.save(movement);

        if (saved.getQuality() != CustomerReturnQuality.OK) {
            qualityInspectionService.createPendingInspection(saved);
        }

        return toResponse(saved);
    }

    private StockEntry resolveStockEntry(CreateCustomerReturnRequest request, Product product) {
        if (request.stockEntryId() != null) {
            StockEntry entry = stockEntryRepository.findById(request.stockEntryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Stock entry not found: " + request.stockEntryId()));
            entry.setQuantityCurrent((entry.getQuantityCurrent() == null ? 0 : entry.getQuantityCurrent()) + request.quantity());
            applyQuality(entry, request.quality());
            return entry;
        }
        if (request.expiryDate() == null) {
            throw new BadRequestException("expiryDate is required when creating a new returned batch");
        }
        StockEntry entry = new StockEntry();
        entry.setProduct(product);
        entry.setBatchNo(request.batchNo());
        entry.setQuantityInitial(request.quantity());
        entry.setQuantityCurrent(request.quantity());
        entry.setQuantityReserved(0);
        entry.setExpiryDate(request.expiryDate());
        entry.setReceivedDate(timeService.nowDate());
        entry.setSupplier("CUSTOMER_RETURN");
        entry.setPurchasePrice(request.purchasePrice() == null ? BigDecimal.ZERO : request.purchasePrice());
        applyQuality(entry, request.quality());
        return stockEntryRepository.save(entry);
    }

    private void applyQuality(StockEntry entry, CustomerReturnQuality quality) {
        if (quality == CustomerReturnQuality.OK) {
            entry.setStatus(BatchStatus.ACTIVE);
        }
        if (quality == CustomerReturnQuality.DAMAGED || quality == CustomerReturnQuality.QUARANTINE) {
            entry.setStatus(BatchStatus.QUARANTINE);
        }
        if (quality == CustomerReturnQuality.EXPIRED) {
            entry.setStatus(BatchStatus.EXPIRED);
        }
    }

    private CustomerReturnResponse toResponse(CustomerReturn customerReturn) {
        return new CustomerReturnResponse(
                customerReturn.getId(),
                customerReturn.getReturnNo(),
                customerReturn.getOrder() == null ? null : customerReturn.getOrder().getId(),
                customerReturn.getOrder() == null ? null : customerReturn.getOrder().getOrderNo(),
                customerReturn.getProduct().getId(),
                customerReturn.getProduct().getName(),
                customerReturn.getStockEntry() == null ? null : customerReturn.getStockEntry().getId(),
                customerReturn.getQuantity(),
                customerReturn.getQuality(),
                customerReturn.getReason(),
                customerReturn.getReturnedAt()
        );
    }
}