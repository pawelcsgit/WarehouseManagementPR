package com.project.warehouse.orders.customer.application;

import com.project.warehouse.orders.customer.dto.CreateCustomerOrderItemRequest;
import com.project.warehouse.orders.customer.dto.CreateCustomerOrderRequest;
import com.project.warehouse.orders.customer.dto.CustomerOrderResponse;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.InsufficientStockException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.shared.idempotency.application.IdempotencyService;
import com.project.warehouse.orders.customer.mapper.CustomerOrderMapper;
import com.project.warehouse.tasks.picking.application.PickTaskService;
import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.stock.domain.BatchStatus;
import com.project.warehouse.orders.customer.domain.CustomerOrder;
import com.project.warehouse.orders.customer.domain.CustomerOrderItem;
import com.project.warehouse.orders.customer.domain.CustomerOrderReservation;
import com.project.warehouse.orders.customer.domain.CustomerOrderStatus;
import com.project.warehouse.orders.customer.domain.CustomerOrderStatusHistory;
import com.project.warehouse.stock.domain.MovementType;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.stock.domain.StockMovement;
import com.project.warehouse.orders.customer.infrastructure.CustomerOrderRepository;
import com.project.warehouse.orders.customer.infrastructure.CustomerOrderReservationRepository;
import com.project.warehouse.orders.customer.infrastructure.CustomerOrderStatusHistoryRepository;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import com.project.warehouse.stock.infrastructure.StockMovementRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class CustomerOrderService {

    private static final DateTimeFormatter ORDER_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final CustomerOrderRepository orderRepository;
    private final CustomerOrderReservationRepository reservationRepository;
    private final CustomerOrderStatusHistoryRepository statusHistoryRepository;
    private final ProductRepository productRepository;
    private final StockEntryRepository stockEntryRepository;
    private final StockMovementRepository stockMovementRepository;
    private final PickTaskService pickTaskService;
    private final TimeService timeService;
    private final IdempotencyService idempotencyService;

    public CustomerOrderService(CustomerOrderRepository orderRepository,
                                CustomerOrderReservationRepository reservationRepository,
                                CustomerOrderStatusHistoryRepository statusHistoryRepository,
                                ProductRepository productRepository,
                                StockEntryRepository stockEntryRepository,
                                StockMovementRepository stockMovementRepository,
                                PickTaskService pickTaskService,
                                TimeService timeService,
                                IdempotencyService idempotencyService) {
        this.orderRepository = orderRepository;
        this.reservationRepository = reservationRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.productRepository = productRepository;
        this.stockEntryRepository = stockEntryRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.pickTaskService = pickTaskService;
        this.timeService = timeService;
        this.idempotencyService = idempotencyService;
    }

    @Transactional
    public CustomerOrderResponse create(CreateCustomerOrderRequest request) {
        return createOrder(request);
    }

    @Transactional
    public CustomerOrderResponse create(CreateCustomerOrderRequest request, String idempotencyKey) {
        return idempotencyService.executeRequired(
                "CUSTOMER_ORDER_CREATE",
                idempotencyKey,
                request,
                CustomerOrderResponse.class,
                () -> createOrder(request)
        );
    }

    private CustomerOrderResponse createOrder(CreateCustomerOrderRequest request) {
        CustomerOrder order = new CustomerOrder();
        order.setOrderNo(generateOrderNo());
        order.setCustomerName(request.customerName().trim());
        order.setStatus(CustomerOrderStatus.NEW);

        for (CreateCustomerOrderItemRequest itemRequest : request.items()) {
            Product product = productRepository.findById(itemRequest.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Nie udało się złożyć zamówienia - produkt nie istnieje: " + itemRequest.productId()));

            CustomerOrderItem item = new CustomerOrderItem();
            item.setProduct(product);
            item.setRequestedQuantity(itemRequest.quantity());
            item.setReservedQuantity(0);
            item.setIssuedQuantity(0);
            order.addItem(item);
        }

        CustomerOrder saved = orderRepository.save(order);
        addStatusHistory(saved, null, CustomerOrderStatus.NEW);
        reserveOrder(saved);
        changeStatus(saved, CustomerOrderStatus.RESERVED);
        return toResponse(saved);
    }

    public Page<CustomerOrderResponse> getOrders(Pageable pageable) {
        return orderRepository.findAll(pageable)
                .map(order -> CustomerOrderMapper.toResponse(order, List.of()));
    }

    public CustomerOrderResponse getById(Long id) {
        CustomerOrder order = findOrder(id);
        return toResponse(order);
    }

    @Transactional
    public CustomerOrderResponse reserve(Long id) {
        CustomerOrder order = findOrder(id);
        if (order.getStatus() == CustomerOrderStatus.RESERVED || order.getStatus() == CustomerOrderStatus.READY_FOR_PICKUP) {
            return toResponse(order);
        }
        if (order.getStatus() != CustomerOrderStatus.NEW) {
            throw new ConflictException("Only NEW orders can be reserved");
        }

        reserveOrder(order);
        changeStatus(order, CustomerOrderStatus.RESERVED);
        return toResponse(order);
    }

    @Transactional
    public CustomerOrderResponse pickup(Long id) {
        CustomerOrder order = findOrder(id);
        if (order.getStatus() != CustomerOrderStatus.READY_FOR_PICKUP && order.getStatus() != CustomerOrderStatus.RESERVED) {
            throw new ConflictException("Only reserved orders can be picked up");
        }
        if (pickTaskService.hasBlockingOpenTasks(order.getId())) {
            throw new ConflictException("Order has unfinished pick tasks");
        }

        List<CustomerOrderReservation> reservations = reservationRepository.findByOrderIdOrderByIdAsc(order.getId());
        if (reservations.isEmpty()) {
            throw new ConflictException("Order has no reserved stock");
        }

        String operationId = UUID.randomUUID().toString();
        Map<Long, Integer> issuedByItemId = new HashMap<>();

        for (CustomerOrderReservation reservation : reservations) {
            StockEntry entry = reservation.getStockEntry();
            validateIssuableForPickup(order, entry);

            int quantity = reservation.getQuantity();
            int current = safe(entry.getQuantityCurrent());
            int reserved = safe(entry.getQuantityReserved());

            if (current < quantity || reserved < quantity) {
                throw new ConflictException("Reserved stock is no longer available for order: " + order.getOrderNo());
            }

            entry.setQuantityCurrent(current - quantity);
            entry.setQuantityReserved(reserved - quantity);
            refreshBatchStatus(entry);

            StockMovement movement = new StockMovement();
            movement.setProduct(reservation.getOrderItem().getProduct());
            movement.setStockEntry(entry);
            movement.setMovementType(MovementType.OUT);
            movement.setQuantity(quantity);
            movement.setMovedAt(timeService.nowDateTime());
            movement.setReason("ORDER:" + order.getOrderNo());
            movement.setOperationId(operationId);
            stockMovementRepository.save(movement);

            issuedByItemId.merge(reservation.getOrderItem().getId(), quantity, Integer::sum);
        }

        for (CustomerOrderItem item : order.getItems()) {
            int issued = issuedByItemId.getOrDefault(item.getId(), 0);
            item.setIssuedQuantity(item.getIssuedQuantity() + issued);
            item.setReservedQuantity(Math.max(0, item.getReservedQuantity() - issued));
        }

        reservationRepository.deleteByOrderId(order.getId());
        changeStatus(order, CustomerOrderStatus.COMPLETED);
        return toResponse(order);
    }

    @Transactional
    public CustomerOrderResponse cancel(Long id) {
        CustomerOrder order = findOrder(id);
        if (order.getStatus() == CustomerOrderStatus.COMPLETED) {
            throw new ConflictException("Completed orders cannot be cancelled");
        }
        if (order.getStatus() == CustomerOrderStatus.CANCELLED) {
            return toResponse(order);
        }

        pickTaskService.cancelTasksForOrder(order);
        releaseReservations(order);
        changeStatus(order, CustomerOrderStatus.CANCELLED);
        return toResponse(order);
    }

    private void reserveOrder(CustomerOrder order) {
        for (CustomerOrderItem item : order.getItems()) {
            reserveItem(order, item);
        }
    }

    private void reserveItem(CustomerOrder order, CustomerOrderItem item) {
        int toReserve = item.getRequestedQuantity() - item.getReservedQuantity();
        if (toReserve <= 0) {
            return;
        }

        List<StockEntry> fifoEntries = stockEntryRepository.findFifoEntriesForUpdate(item.getProduct().getId(), timeService.nowDate());
        for (StockEntry entry : fifoEntries) {
            if (toReserve == 0) {
                break;
            }

            int available = entry.getQuantityAvailable();
            if (available <= 0) {
                continue;
            }

            int taken = Math.min(available, toReserve);
            entry.setQuantityReserved(safe(entry.getQuantityReserved()) + taken);
            refreshBatchStatus(entry);
            item.setReservedQuantity(item.getReservedQuantity() + taken);

            CustomerOrderReservation reservation = new CustomerOrderReservation();
            reservation.setOrder(order);
            reservation.setOrderItem(item);
            reservation.setStockEntry(entry);
            reservation.setQuantity(taken);
            CustomerOrderReservation savedReservation = reservationRepository.save(reservation);
            pickTaskService.createForReservation(order, item, savedReservation);

            toReserve -= taken;
        }

        if (toReserve > 0) {
            throw new InsufficientStockException("Nie udało się złożyć zamówienia - brak dostępnego stanu produktu: " + item.getProduct().getName());
        }
    }

    private void releaseReservations(CustomerOrder order) {
        List<CustomerOrderReservation> reservations = reservationRepository.findByOrderIdOrderByIdAsc(order.getId());
        for (CustomerOrderReservation reservation : reservations) {
            StockEntry entry = reservation.getStockEntry();
            int reserved = safe(entry.getQuantityReserved());
            entry.setQuantityReserved(Math.max(0, reserved - reservation.getQuantity()));
            refreshBatchStatus(entry);
        }

        for (CustomerOrderItem item : order.getItems()) {
            item.setReservedQuantity(0);
        }

        reservationRepository.deleteByOrderId(order.getId());
    }

    private void validateIssuableForPickup(CustomerOrder order, StockEntry entry) {
        if (entry.getExpiryDate().isBefore(timeService.nowDate())) {
            throw new ConflictException("Cannot issue expired stock entry " + entry.getId() + " for order: " + order.getOrderNo());
        }
        if (entry.getStatus() != BatchStatus.ACTIVE && entry.getStatus() != BatchStatus.RESERVED) {
            throw new ConflictException("Cannot issue stock entry with status " + entry.getStatus() + " for order: " + order.getOrderNo());
        }
    }

    private void refreshBatchStatus(StockEntry entry) {
        if (entry.getStatus() != BatchStatus.ACTIVE && entry.getStatus() != BatchStatus.RESERVED) {
            return;
        }
        int current = safe(entry.getQuantityCurrent());
        int reserved = safe(entry.getQuantityReserved());
        if (current <= 0) {
            entry.setStatus(BatchStatus.DISPOSED);
        } else if (reserved > 0) {
            entry.setStatus(BatchStatus.RESERVED);
        } else {
            entry.setStatus(BatchStatus.ACTIVE);
        }
    }

    private CustomerOrder findOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + id));
    }

    private void changeStatus(CustomerOrder order, CustomerOrderStatus newStatus) {
        CustomerOrderStatus oldStatus = order.getStatus();
        order.setStatus(newStatus);
        addStatusHistory(order, oldStatus, newStatus);
    }

    private void addStatusHistory(CustomerOrder order, CustomerOrderStatus oldStatus, CustomerOrderStatus newStatus) {
        CustomerOrderStatusHistory history = new CustomerOrderStatusHistory();
        history.setOrder(order);
        history.setOldStatus(oldStatus);
        history.setNewStatus(newStatus);
        history.setChangedAt(timeService.nowDateTime());
        statusHistoryRepository.save(history);
    }

    private CustomerOrderResponse toResponse(CustomerOrder order) {
        return CustomerOrderMapper.toResponse(
                order,
                statusHistoryRepository.findByOrderIdOrderByChangedAtDesc(order.getId())
        );
    }

    private String generateOrderNo() {
        String prefix = "ORD-" + timeService.nowDateTime().format(ORDER_DATE_FORMAT) + "-";
        for (int attempt = 0; attempt < 5; attempt++) {
            String orderNo = prefix + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            if (!orderRepository.existsByOrderNo(orderNo)) {
                return orderNo;
            }
        }
        throw new IllegalStateException("Could not generate unique order number");
    }

    private int safe(Integer value) {
        return value == null ? 0 : value;
    }
}
