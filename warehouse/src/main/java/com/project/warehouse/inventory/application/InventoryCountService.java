package com.project.warehouse.inventory.application;

import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.inventory.domain.InventoryCount;
import com.project.warehouse.inventory.domain.InventoryCountItem;
import com.project.warehouse.inventory.domain.InventoryCountStatus;
import com.project.warehouse.inventory.dto.CountInventoryItemRequest;
import com.project.warehouse.inventory.dto.CreateInventoryCountRequest;
import com.project.warehouse.inventory.dto.InventoryCountItemResponse;
import com.project.warehouse.inventory.dto.InventoryCountResponse;
import com.project.warehouse.inventory.infrastructure.InventoryCountRepository;
import com.project.warehouse.stock.domain.MovementType;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.stock.domain.StockMovement;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import com.project.warehouse.stock.infrastructure.StockMovementRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class InventoryCountService {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private final InventoryCountRepository countRepository;
    private final StockEntryRepository stockEntryRepository;
    private final StockMovementRepository stockMovementRepository;
    private final TimeService timeService;

    public InventoryCountService(InventoryCountRepository countRepository, StockEntryRepository stockEntryRepository, StockMovementRepository stockMovementRepository, TimeService timeService) {
        this.countRepository = countRepository;
        this.stockEntryRepository = stockEntryRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.timeService = timeService;
    }

    @Transactional
    public InventoryCountResponse create(CreateInventoryCountRequest request) {
        InventoryCount count = new InventoryCount();
        count.setCountNo("IC-" + timeService.nowDateTime().format(FORMAT));
        count.setStatus(InventoryCountStatus.OPEN);
        for (Long entryId : request.stockEntryIds()) {
            StockEntry entry = stockEntryRepository.findById(entryId).orElseThrow(() -> new ResourceNotFoundException("Stock entry not found: " + entryId));
            InventoryCountItem item = new InventoryCountItem();
            item.setStockEntry(entry);
            item.setSystemQuantity(entry.getQuantityCurrent() == null ? 0 : entry.getQuantityCurrent());
            count.addItem(item);
        }
        return toResponse(countRepository.save(count));
    }

    public Page<InventoryCountResponse> getAll(Pageable pageable) { return countRepository.findAll(pageable).map(this::toResponse); }
    public InventoryCountResponse getById(Long id) { return toResponse(findCount(id)); }

    @Transactional
    public InventoryCountResponse countItem(Long countId, Long itemId, CountInventoryItemRequest request) {
        InventoryCount count = findCount(countId);
        if (count.getStatus() != InventoryCountStatus.OPEN && count.getStatus() != InventoryCountStatus.COUNTED) throw new ConflictException("Inventory count cannot be edited in status " + count.getStatus());
        InventoryCountItem item = findItem(count, itemId);
        item.setCountedQuantity(request.countedQuantity());
        count.setStatus(InventoryCountStatus.COUNTED);
        count.setCountedAt(timeService.nowDateTime());
        return toResponse(count);
    }

    @Transactional
    public InventoryCountResponse approve(Long countId) {
        InventoryCount count = findCount(countId);
        if (count.getStatus() != InventoryCountStatus.COUNTED) throw new ConflictException("Only COUNTED inventory can be approved");
        String operationId = UUID.randomUUID().toString();
        for (InventoryCountItem item : count.getItems()) {
            if (item.getCountedQuantity() == null) throw new ConflictException("All items must be counted before approval");
            int diff = item.getDifference();
            if (diff != 0) {
                StockEntry entry = item.getStockEntry();
                entry.setQuantityCurrent(item.getCountedQuantity());
                StockMovement movement = new StockMovement();
                movement.setProduct(entry.getProduct());
                movement.setStockEntry(entry);
                movement.setMovementType(MovementType.ADJUSTMENT);
                movement.setQuantity(diff);
                movement.setMovedAt(timeService.nowDateTime());
                movement.setReason("INVENTORY:" + count.getCountNo());
                movement.setOperationId(operationId);
                stockMovementRepository.save(movement);
            }
        }
        count.setStatus(InventoryCountStatus.APPROVED);
        count.setApprovedAt(timeService.nowDateTime());
        return toResponse(count);
    }

    @Transactional
    public InventoryCountResponse cancel(Long countId) {
        InventoryCount count = findCount(countId);
        if (count.getStatus() == InventoryCountStatus.APPROVED) throw new ConflictException("Approved inventory count cannot be cancelled");
        count.setStatus(InventoryCountStatus.CANCELLED);
        return toResponse(count);
    }

    private InventoryCount findCount(Long id) { return countRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Inventory count not found: " + id)); }
    private InventoryCountItem findItem(InventoryCount count, Long itemId) { return count.getItems().stream().filter(i -> i.getId().equals(itemId)).findFirst().orElseThrow(() -> new ResourceNotFoundException("Inventory count item not found: " + itemId)); }
    private InventoryCountResponse toResponse(InventoryCount count) {
        List<InventoryCountItemResponse> items = count.getItems().stream().map(item -> new InventoryCountItemResponse(item.getId(), item.getStockEntry().getId(), item.getStockEntry().getProduct().getName(), item.getStockEntry().getBatchNo(), item.getSystemQuantity(), item.getCountedQuantity(), item.getDifference())).toList();
        return new InventoryCountResponse(count.getId(), count.getCountNo(), count.getStatus(), count.getCountedAt(), count.getApprovedAt(), items);
    }
}