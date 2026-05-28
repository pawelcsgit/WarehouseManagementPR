package com.project.warehouse.tasks.picking.application;

import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.tasks.picking.dto.ConfirmPickTaskRequest;
import com.project.warehouse.tasks.picking.dto.PickTaskResponse;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.stock.domain.BatchStatus;
import com.project.warehouse.orders.customer.domain.CustomerOrder;
import com.project.warehouse.orders.customer.domain.CustomerOrderItem;
import com.project.warehouse.orders.customer.domain.CustomerOrderReservation;
import com.project.warehouse.orders.customer.domain.CustomerOrderStatus;
import com.project.warehouse.orders.customer.domain.CustomerOrderStatusHistory;
import com.project.warehouse.tasks.picking.domain.PickTask;
import com.project.warehouse.tasks.picking.domain.PickTaskStatus;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.location.domain.WarehouseLocation;
import com.project.warehouse.orders.customer.infrastructure.CustomerOrderReservationRepository;
import com.project.warehouse.orders.customer.infrastructure.CustomerOrderStatusHistoryRepository;
import com.project.warehouse.tasks.picking.infrastructure.PickTaskRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class PickTaskService {

    private static final DateTimeFormatter TASK_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final PickTaskRepository taskRepository;
    private final CustomerOrderReservationRepository reservationRepository;
    private final CustomerOrderStatusHistoryRepository statusHistoryRepository;
    private final TimeService timeService;

    public PickTaskService(PickTaskRepository taskRepository,
                           CustomerOrderReservationRepository reservationRepository,
                           CustomerOrderStatusHistoryRepository statusHistoryRepository,
                           TimeService timeService) {
        this.taskRepository = taskRepository;
        this.reservationRepository = reservationRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.timeService = timeService;
    }

    public Page<PickTaskResponse> getTasks(PickTaskStatus status, Long orderId, Pageable pageable) {
        Page<PickTask> page;
        if (orderId != null && status != null) {
            page = taskRepository.findByOrderIdAndStatus(orderId, status, pageable);
        } else if (orderId != null) {
            page = taskRepository.findByOrderId(orderId, pageable);
        } else if (status != null) {
            page = taskRepository.findByStatus(status, pageable);
        } else {
            page = taskRepository.findAll(pageable);
        }
        return page.map(this::toResponse);
    }

    public PickTaskResponse getById(Long id) {
        return toResponse(findTask(id));
    }

    @Transactional
    public PickTask createForReservation(CustomerOrder order, CustomerOrderItem item, CustomerOrderReservation reservation) {
        PickTask task = new PickTask();
        task.setTaskNo(generateTaskNo());
        task.setOrder(order);
        task.setOrderItem(item);
        task.setStockEntry(reservation.getStockEntry());
        task.setProduct(item.getProduct());
        task.setSourceLocation(reservation.getStockEntry().getLocation());
        task.setQuantityRequested(reservation.getQuantity());
        task.setQuantityPicked(0);
        task.setStatus(PickTaskStatus.OPEN);
        return taskRepository.save(task);
    }

    @Transactional
    public PickTaskResponse start(Long id) {
        PickTask task = findTask(id);
        if (task.getStatus() != PickTaskStatus.OPEN) {
            throw new ConflictException("Only OPEN pick tasks can be started");
        }
        task.setStatus(PickTaskStatus.IN_PROGRESS);
        return toResponse(task);
    }

    @Transactional
    public PickTaskResponse confirm(Long id, ConfirmPickTaskRequest request) {
        PickTask task = findTask(id);
        if (task.getStatus() == PickTaskStatus.PICKED || task.getStatus() == PickTaskStatus.SHORT_PICKED) {
            return toResponse(task);
        }
        if (task.getStatus() == PickTaskStatus.CANCELLED) {
            throw new ConflictException("Cancelled pick task cannot be confirmed");
        }

        validateScanData(task, request);

        int requested = safe(task.getQuantityRequested());
        int picked = request == null || request.pickedQuantity() == null ? requested : request.pickedQuantity();
        if (picked < 0 || picked > requested) {
            throw new BadRequestException("Picked quantity must be between 0 and requested quantity");
        }

        if (picked < requested) {
            applyShortPick(task, requested - picked, request == null ? null : request.shortageReason());
            task.setStatus(PickTaskStatus.SHORT_PICKED);
            task.setShortageReason(blankToNull(request == null ? null : request.shortageReason()));
        } else {
            task.setStatus(PickTaskStatus.PICKED);
        }

        task.setQuantityPicked(picked);
        task.setPickedBy(blankToNull(request == null ? null : request.pickedBy()));
        task.setPickedAt(timeService.nowDateTime());
        markOrderReadyIfPickingCompleted(task);
        return toResponse(task);
    }

    @Transactional
    public void cancelTasksForOrder(CustomerOrder order) {
        if (order == null || order.getId() == null) {
            return;
        }
        List<PickTask> tasks = taskRepository.findByOrderIdOrderByIdAsc(order.getId());
        for (PickTask task : tasks) {
            if (task.getStatus() != PickTaskStatus.CANCELLED) {
                task.setStatus(PickTaskStatus.CANCELLED);
            }
        }
    }

    public boolean hasBlockingOpenTasks(Long orderId) {
        return taskRepository.existsByOrderIdAndStatusIn(orderId, List.of(PickTaskStatus.OPEN, PickTaskStatus.IN_PROGRESS));
    }

    private void applyShortPick(PickTask task, int shortage, String shortageReason) {
        CustomerOrderReservation reservation = reservationRepository
                .findByOrderItemIdAndStockEntryId(task.getOrderItem().getId(), task.getStockEntry().getId())
                .orElseThrow(() -> new ConflictException("Reservation not found for pick task: " + task.getTaskNo()));

        int reservationQuantity = safe(reservation.getQuantity());
        int newReservationQuantity = Math.max(0, reservationQuantity - shortage);
        StockEntry entry = reservation.getStockEntry();
        int reserved = safe(entry.getQuantityReserved());
        entry.setQuantityReserved(Math.max(0, reserved - shortage));
        refreshBatchStatus(entry);

        CustomerOrderItem item = reservation.getOrderItem();
        item.setReservedQuantity(Math.max(0, safe(item.getReservedQuantity()) - shortage));

        if (newReservationQuantity == 0) {
            reservationRepository.delete(reservation);
        } else {
            reservation.setQuantity(newReservationQuantity);
        }
    }

    private void validateScanData(PickTask task, ConfirmPickTaskRequest request) {
        if (request == null) {
            return;
        }
        if (request.barcode() != null && !request.barcode().isBlank()
                && !request.barcode().trim().equalsIgnoreCase(task.getProduct().getBarcode())) {
            throw new BadRequestException("Scanned barcode does not match pick task product");
        }
        if (request.batchNo() != null && !request.batchNo().isBlank()
                && !request.batchNo().trim().equalsIgnoreCase(task.getStockEntry().getBatchNo())) {
            throw new BadRequestException("Scanned batch number does not match pick task batch");
        }
        if (request.sourceLocationCode() != null && !request.sourceLocationCode().isBlank()) {
            WarehouseLocation sourceLocation = task.getSourceLocation();
            if (sourceLocation == null || !request.sourceLocationCode().trim().equalsIgnoreCase(sourceLocation.getCode())) {
                throw new BadRequestException("Scanned source location does not match pick task location");
            }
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

    private void markOrderReadyIfPickingCompleted(PickTask task) {
        CustomerOrder order = task.getOrder();
        if (order.getStatus() != CustomerOrderStatus.RESERVED) {
            return;
        }
        boolean hasOpenTasks = taskRepository.existsByOrderIdAndStatusIn(
                order.getId(),
                List.of(PickTaskStatus.OPEN, PickTaskStatus.IN_PROGRESS)
        );
        if (hasOpenTasks) {
            return;
        }
        if (reservationRepository.findByOrderIdOrderByIdAsc(order.getId()).isEmpty()) {
            return;
        }

        CustomerOrderStatus oldStatus = order.getStatus();
        order.setStatus(CustomerOrderStatus.READY_FOR_PICKUP);

        CustomerOrderStatusHistory history = new CustomerOrderStatusHistory();
        history.setOrder(order);
        history.setOldStatus(oldStatus);
        history.setNewStatus(CustomerOrderStatus.READY_FOR_PICKUP);
        history.setChangedAt(timeService.nowDateTime());
        statusHistoryRepository.save(history);
    }

    private PickTask findTask(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pick task not found: " + id));
    }

    private PickTaskResponse toResponse(PickTask task) {
        WarehouseLocation sourceLocation = task.getSourceLocation();
        return new PickTaskResponse(
                task.getId(),
                task.getTaskNo(),
                task.getStatus(),
                task.getOrder().getId(),
                task.getOrder().getOrderNo(),
                task.getOrderItem().getId(),
                task.getProduct().getId(),
                task.getProduct().getName(),
                task.getProduct().getBarcode(),
                task.getStockEntry().getId(),
                task.getStockEntry().getBatchNo(),
                sourceLocation == null ? null : sourceLocation.getId(),
                sourceLocation == null ? null : sourceLocation.getCode(),
                task.getQuantityRequested(),
                task.getQuantityPicked(),
                task.getAssignedTo(),
                task.getPickedAt(),
                task.getPickedBy(),
                task.getShortageReason(),
                task.getCreatedAt()
        );
    }

    private String generateTaskNo() {
        String prefix = "PICK-" + timeService.nowDateTime().format(TASK_DATE_FORMAT) + "-";
        for (int attempt = 0; attempt < 5; attempt++) {
            String taskNo = prefix + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            if (!taskRepository.existsByTaskNo(taskNo)) {
                return taskNo;
            }
        }
        throw new IllegalStateException("Could not generate unique pick task number");
    }

    private int safe(Integer value) {
        return value == null ? 0 : value;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}