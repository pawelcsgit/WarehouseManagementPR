package com.project.warehouse.orders.purchase.application;

import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.catalog.supplier.domain.Supplier;
import com.project.warehouse.catalog.supplier.infrastructure.SupplierRepository;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.orders.purchase.domain.PurchaseOrder;
import com.project.warehouse.orders.purchase.domain.PurchaseOrderItem;
import com.project.warehouse.orders.purchase.domain.PurchaseOrderStatus;
import com.project.warehouse.orders.purchase.dto.*;
import com.project.warehouse.orders.purchase.infrastructure.PurchaseOrderRepository;
import com.project.warehouse.stock.application.StockService;
import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.stock.dto.ReceiveStockRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class PurchaseOrderService {

    private static final DateTimeFormatter ORDER_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final PurchaseOrderRepository orderRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final StockService stockService;
    private final TimeService timeService;

    public PurchaseOrderService(PurchaseOrderRepository orderRepository,
                                SupplierRepository supplierRepository,
                                ProductRepository productRepository,
                                StockService stockService,
                                TimeService timeService) {
        this.orderRepository = orderRepository;
        this.supplierRepository = supplierRepository;
        this.productRepository = productRepository;
        this.stockService = stockService;
        this.timeService = timeService;
    }

    @Transactional
    public PurchaseOrderResponse create(CreatePurchaseOrderRequest request) {
        Supplier supplier = supplierRepository.findById(request.supplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found: " + request.supplierId()));
        PurchaseOrder order = new PurchaseOrder();
        order.setOrderNo(generateOrderNo());
        order.setSupplier(supplier);
        order.setExpectedDate(request.expectedDate());
        order.setStatus(PurchaseOrderStatus.DRAFT);

        for (CreatePurchaseOrderItemRequest itemRequest : request.items()) {
            Product product = productRepository.findById(itemRequest.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + itemRequest.productId()));
            PurchaseOrderItem item = new PurchaseOrderItem();
            item.setProduct(product);
            item.setOrderedQuantity(itemRequest.quantity());
            item.setReceivedQuantity(0);
            item.setUnitPrice(itemRequest.unitPrice());
            order.addItem(item);
        }
        return toResponse(orderRepository.save(order));
    }

    public Page<PurchaseOrderResponse> getOrders(Long supplierId, PurchaseOrderStatus status, Pageable pageable) {
        return orderRepository.findByFilters(supplierId, status, pageable).map(this::toResponse);
    }

    public PurchaseOrderResponse getById(Long id) {
        return toResponse(findOrder(id));
    }

    @Transactional
    public PurchaseOrderResponse markOrdered(Long id) {
        PurchaseOrder order = findOrder(id);
        if (order.getStatus() != PurchaseOrderStatus.DRAFT) {
            throw new ConflictException("Only DRAFT purchase orders can be ordered");
        }
        order.setStatus(PurchaseOrderStatus.ORDERED);
        return toResponse(order);
    }

    @Transactional
    public PurchaseOrderResponse cancel(Long id) {
        PurchaseOrder order = findOrder(id);
        if (order.getStatus() == PurchaseOrderStatus.RECEIVED) {
            throw new ConflictException("Received purchase orders cannot be cancelled");
        }
        order.setStatus(PurchaseOrderStatus.CANCELLED);
        return toResponse(order);
    }

    @Transactional
    public PurchaseOrderResponse receiveItem(Long orderId, Long itemId, ReceivePurchaseOrderItemRequest request) {
        PurchaseOrder order = findOrder(orderId);
        if (order.getStatus() == PurchaseOrderStatus.CANCELLED || order.getStatus() == PurchaseOrderStatus.RECEIVED) {
            throw new ConflictException("Purchase order cannot receive stock in status " + order.getStatus());
        }
        PurchaseOrderItem item = order.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order item not found: " + itemId));

        int alreadyReceived = item.getReceivedQuantity() == null ? 0 : item.getReceivedQuantity();
        if (alreadyReceived + request.quantity() > item.getOrderedQuantity()) {
            throw new ConflictException("Received quantity exceeds ordered quantity");
        }

        stockService.receive(new ReceiveStockRequest(
                item.getProduct().getId(),
                request.batchNo(),
                request.quantity(),
                request.expiryDate(),
                request.receivedDate(),
                order.getSupplier().getName(),
                request.purchasePrice()
        ));

        item.setReceivedQuantity(alreadyReceived + request.quantity());
        refreshStatus(order);
        return toResponse(order);
    }

    private void refreshStatus(PurchaseOrder order) {
        boolean anyReceived = order.getItems().stream().anyMatch(i -> i.getReceivedQuantity() != null && i.getReceivedQuantity() > 0);
        boolean allReceived = order.getItems().stream().allMatch(i -> i.getReceivedQuantity() != null && i.getReceivedQuantity() >= i.getOrderedQuantity());
        if (allReceived) {
            order.setStatus(PurchaseOrderStatus.RECEIVED);
        } else if (anyReceived) {
            order.setStatus(PurchaseOrderStatus.PARTIALLY_RECEIVED);
        } else if (order.getStatus() == PurchaseOrderStatus.DRAFT) {
            order.setStatus(PurchaseOrderStatus.ORDERED);
        }
    }

    private PurchaseOrder findOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found: " + id));
    }

    private PurchaseOrderResponse toResponse(PurchaseOrder order) {
        List<PurchaseOrderItemResponse> items = order.getItems().stream()
                .map(item -> new PurchaseOrderItemResponse(
                        item.getId(),
                        item.getProduct().getId(),
                        item.getProduct().getName(),
                        item.getOrderedQuantity(),
                        item.getReceivedQuantity(),
                        item.getUnitPrice()
                ))
                .toList();
        return new PurchaseOrderResponse(
                order.getId(),
                order.getOrderNo(),
                order.getSupplier().getId(),
                order.getSupplier().getName(),
                order.getStatus(),
                order.getExpectedDate(),
                items,
                order.getCreatedAt()
        );
    }

    private String generateOrderNo() {
        return "PO-" + timeService.nowDateTime().format(ORDER_DATE_FORMAT);
    }
}