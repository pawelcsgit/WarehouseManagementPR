package com.project.warehouse.tasks.putaway.application;

import com.project.warehouse.tasks.putaway.dto.ConfirmPutawayTaskRequest;
import com.project.warehouse.tasks.putaway.dto.CreatePutawayTaskRequest;
import com.project.warehouse.tasks.putaway.dto.PutawayTaskResponse;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.location.application.WarehouseLocationCapacityService;
import com.project.warehouse.stock.domain.MovementType;
import com.project.warehouse.tasks.putaway.domain.PutawayTask;
import com.project.warehouse.tasks.putaway.domain.PutawayTaskStatus;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.stock.domain.StockMovement;
import com.project.warehouse.location.domain.WarehouseLocation;
import com.project.warehouse.tasks.putaway.infrastructure.PutawayTaskRepository;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import com.project.warehouse.stock.infrastructure.StockMovementRepository;
import com.project.warehouse.location.infrastructure.WarehouseLocationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class PutawayTaskService {

    private static final DateTimeFormatter TASK_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final PutawayTaskRepository taskRepository;
    private final StockEntryRepository stockEntryRepository;
    private final WarehouseLocationRepository locationRepository;
    private final StockMovementRepository stockMovementRepository;
    private final WarehouseLocationCapacityService capacityService;
    private final TimeService timeService;

    public PutawayTaskService(PutawayTaskRepository taskRepository,
                              StockEntryRepository stockEntryRepository,
                              WarehouseLocationRepository locationRepository,
                              StockMovementRepository stockMovementRepository,
                              WarehouseLocationCapacityService capacityService,
                              TimeService timeService) {
        this.taskRepository = taskRepository;
        this.stockEntryRepository = stockEntryRepository;
        this.locationRepository = locationRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.capacityService = capacityService;
        this.timeService = timeService;
    }

    public Page<PutawayTaskResponse> getTasks(PutawayTaskStatus status, Pageable pageable) {
        Page<PutawayTask> page = status == null
                ? taskRepository.findAll(pageable)
                : taskRepository.findByStatus(status, pageable);
        return page.map(this::toResponse);
    }

    public PutawayTaskResponse getById(Long id) {
        return toResponse(findTask(id));
    }

    @Transactional
    public PutawayTaskResponse create(CreatePutawayTaskRequest request) {
        StockEntry entry = stockEntryRepository.findById(request.stockEntryId())
                .orElseThrow(() -> new ResourceNotFoundException("Stock entry not found: " + request.stockEntryId()));
        WarehouseLocation targetLocation = request.targetLocationId() == null
                ? null
                : findUsableLocation(request.targetLocationId());
        PutawayTask task = createTask(entry, targetLocation, request.assignedTo(), request.notes());
        return toResponse(taskRepository.save(task));
    }

    @Transactional
    public void createForReceivedEntry(StockEntry entry) {
        if (entry == null || entry.getLocation() != null || safe(entry.getQuantityCurrent()) <= 0) {
            return;
        }
        PutawayTask task = createTask(entry, null, null, "Created automatically after stock receive");
        taskRepository.save(task);
    }

    @Transactional
    public PutawayTaskResponse start(Long id) {
        PutawayTask task = findTask(id);
        if (task.getStatus() != PutawayTaskStatus.OPEN) {
            throw new ConflictException("Only OPEN putaway tasks can be started");
        }
        task.setStatus(PutawayTaskStatus.IN_PROGRESS);
        return toResponse(task);
    }

    @Transactional
    public PutawayTaskResponse confirm(Long id, ConfirmPutawayTaskRequest request) {
        PutawayTask task = findTask(id);
        if (task.getStatus() == PutawayTaskStatus.COMPLETED) {
            return toResponse(task);
        }
        if (task.getStatus() == PutawayTaskStatus.CANCELLED) {
            throw new ConflictException("Cancelled putaway task cannot be confirmed");
        }

        WarehouseLocation targetLocation = resolveTargetLocation(task, request);
        capacityService.validateCanStore(targetLocation, task.getStockEntry());
        task.getStockEntry().setLocation(targetLocation);
        task.setTargetLocation(targetLocation);
        task.setStatus(PutawayTaskStatus.COMPLETED);
        task.setCompletedAt(timeService.nowDateTime());
        task.setCompletedBy(blankToNull(request == null ? null : request.completedBy()));
        task.setNotes(mergeNotes(task.getNotes(), request == null ? null : request.notes()));

        StockMovement movement = new StockMovement();
        movement.setProduct(task.getProduct());
        movement.setStockEntry(task.getStockEntry());
        movement.setMovementType(MovementType.TRANSFER);
        movement.setQuantity(0);
        movement.setReason("PUTAWAY:" + task.getTaskNo() + ":" + targetLocation.getCode());
        movement.setOperationId(UUID.randomUUID().toString());
        movement.setMovedAt(timeService.nowDateTime());
        stockMovementRepository.save(movement);

        return toResponse(task);
    }

    @Transactional
    public PutawayTaskResponse cancel(Long id) {
        PutawayTask task = findTask(id);
        if (task.getStatus() == PutawayTaskStatus.COMPLETED) {
            throw new ConflictException("Completed putaway task cannot be cancelled");
        }
        task.setStatus(PutawayTaskStatus.CANCELLED);
        return toResponse(task);
    }

    @Transactional
    public void completeOpenTasksForEntry(StockEntry entry, WarehouseLocation location, String completedBy, String notes) {
        if (entry == null || entry.getId() == null || location == null) {
            return;
        }
        List<PutawayTask> tasks = taskRepository.findByStockEntryIdAndStatusIn(
                entry.getId(),
                List.of(PutawayTaskStatus.OPEN, PutawayTaskStatus.IN_PROGRESS)
        );
        for (PutawayTask task : tasks) {
            task.setTargetLocation(location);
            task.setStatus(PutawayTaskStatus.COMPLETED);
            task.setCompletedAt(timeService.nowDateTime());
            task.setCompletedBy(blankToNull(completedBy));
            task.setNotes(mergeNotes(task.getNotes(), notes));
        }
    }

    private PutawayTask createTask(StockEntry entry, WarehouseLocation targetLocation, String assignedTo, String notes) {
        PutawayTask task = new PutawayTask();
        task.setTaskNo(generateTaskNo());
        task.setStockEntry(entry);
        task.setProduct(entry.getProduct());
        task.setTargetLocation(targetLocation);
        task.setStatus(PutawayTaskStatus.OPEN);
        task.setQuantity(safe(entry.getQuantityCurrent()));
        task.setAssignedTo(blankToNull(assignedTo));
        task.setNotes(blankToNull(notes));
        return task;
    }

    private WarehouseLocation resolveTargetLocation(PutawayTask task, ConfirmPutawayTaskRequest request) {
        if (request != null && request.targetLocationId() != null) {
            return findUsableLocation(request.targetLocationId());
        }
        if (request != null && request.locationCode() != null && !request.locationCode().isBlank()) {
            return locationRepository.findByCodeIgnoreCase(request.locationCode().trim())
                    .map(this::validateUsableLocation)
                    .orElseThrow(() -> new ResourceNotFoundException("Warehouse location not found: " + request.locationCode()));
        }
        if (task.getTargetLocation() != null) {
            return validateUsableLocation(task.getTargetLocation());
        }
        throw new BadRequestException("Target location is required to confirm putaway task");
    }

    private WarehouseLocation findUsableLocation(Long id) {
        WarehouseLocation location = locationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse location not found: " + id));
        return validateUsableLocation(location);
    }

    private WarehouseLocation validateUsableLocation(WarehouseLocation location) {
        if (Boolean.FALSE.equals(location.getActive())) {
            throw new ConflictException("Warehouse location is inactive: " + location.getCode());
        }
        if (Boolean.TRUE.equals(location.getBlocked())) {
            throw new ConflictException("Warehouse location is blocked: " + location.getCode());
        }
        return location;
    }

    private PutawayTask findTask(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Putaway task not found: " + id));
    }

    private PutawayTaskResponse toResponse(PutawayTask task) {
        WarehouseLocation targetLocation = task.getTargetLocation();
        return new PutawayTaskResponse(
                task.getId(),
                task.getTaskNo(),
                task.getStatus(),
                task.getStockEntry().getId(),
                task.getStockEntry().getBatchNo(),
                task.getProduct().getId(),
                task.getProduct().getName(),
                task.getQuantity(),
                targetLocation == null ? null : targetLocation.getId(),
                targetLocation == null ? null : targetLocation.getCode(),
                task.getAssignedTo(),
                task.getCompletedAt(),
                task.getCompletedBy(),
                task.getNotes(),
                task.getCreatedAt()
        );
    }

    private String generateTaskNo() {
        String prefix = "PUT-" + timeService.nowDateTime().format(TASK_DATE_FORMAT) + "-";
        for (int attempt = 0; attempt < 5; attempt++) {
            String taskNo = prefix + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            if (!taskRepository.existsByTaskNo(taskNo)) {
                return taskNo;
            }
        }
        throw new IllegalStateException("Could not generate unique putaway task number");
    }

    private int safe(Integer value) {
        return value == null ? 0 : value;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String mergeNotes(String current, String next) {
        String normalizedNext = blankToNull(next);
        if (normalizedNext == null) {
            return current;
        }
        String normalizedCurrent = blankToNull(current);
        return normalizedCurrent == null ? normalizedNext : normalizedCurrent + " | " + normalizedNext;
    }
}