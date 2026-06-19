package com.project.warehouse.stock.application;

import com.project.warehouse.stock.dto.DisposeStockEntryRequest;
import com.project.warehouse.tasks.putaway.application.PutawayTaskService;
import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.location.application.WarehouseLocationCapacityService;
import com.project.warehouse.stock.dto.IssueStockByBarcodeRequest;
import com.project.warehouse.stock.dto.IssueStockByBatchRequest;
import com.project.warehouse.stock.dto.IssueStockRequest;
import com.project.warehouse.stock.dto.IssueStockResponse;
import com.project.warehouse.stock.dto.MoveStockEntryLocationRequest;
import com.project.warehouse.stock.dto.ReceiveStockByBarcodeRequest;
import com.project.warehouse.stock.dto.ReceiveStockRequest;
import com.project.warehouse.stock.dto.StockEntryResponse;
import com.project.warehouse.stock.dto.StockEntryTimelineEventResponse;
import com.project.warehouse.stock.dto.StockMovementResponse;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.InsufficientStockException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.stock.mapper.StockEntryMapper;
import com.project.warehouse.stock.mapper.StockMovementMapper;
import com.project.warehouse.stock.domain.BatchStatus;
import com.project.warehouse.orders.customer.domain.CustomerOrderReservation;
import com.project.warehouse.shared.idempotency.domain.IdempotencyRecord;
import com.project.warehouse.stock.domain.MovementType;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.catalog.supplier.application.SupplierResolverService;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.stock.domain.StockMovement;
import com.project.warehouse.catalog.supplier.domain.Supplier;
import com.project.warehouse.location.domain.WarehouseLocation;
import com.project.warehouse.orders.customer.infrastructure.CustomerOrderReservationRepository;
import com.project.warehouse.shared.idempotency.infrastructure.IdempotencyRecordRepository;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import com.project.warehouse.stock.infrastructure.StockMovementRepository;
import com.project.warehouse.location.infrastructure.WarehouseLocationRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class StockService {

    private final StockEntryRepository stockEntryRepository;
    private final StockMovementRepository stockMovementRepository;
    private final CustomerOrderReservationRepository reservationRepository;
    private final ProductRepository productRepository;
    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final TimeService timeService;
    private final SupplierResolverService supplierResolverService;
    private final WarehouseLocationRepository locationRepository;
    private final PutawayTaskService putawayTaskService;
    private final WarehouseLocationCapacityService capacityService;

    public StockService(StockEntryRepository stockEntryRepository,
                        StockMovementRepository stockMovementRepository,
                        CustomerOrderReservationRepository reservationRepository,
                        ProductRepository productRepository,
                        IdempotencyRecordRepository idempotencyRecordRepository,
                        TimeService timeService,
                        SupplierResolverService supplierResolverService,
                        WarehouseLocationRepository locationRepository,
                        PutawayTaskService putawayTaskService,
                        WarehouseLocationCapacityService capacityService) {
        this.stockEntryRepository = stockEntryRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.reservationRepository = reservationRepository;
        this.productRepository = productRepository;
        this.idempotencyRecordRepository = idempotencyRecordRepository;
        this.timeService = timeService;
        this.supplierResolverService = supplierResolverService;
        this.locationRepository = locationRepository;
        this.putawayTaskService = putawayTaskService;
        this.capacityService = capacityService;
    }

    @Transactional
    public StockEntryResponse receive(ReceiveStockRequest request) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + request.productId()));

        StockEntry entry = StockEntryMapper.toEntity(request, product);
        entry.setSupplierEntity(findOrCreateSupplier(request.supplier()));
        if (entry.getReceivedDate() == null) {
            entry.setReceivedDate(timeService.nowDate());
        }
        applyDefaultLocation(entry, product);
        StockEntry savedEntry = stockEntryRepository.save(entry);

        StockMovement movement = new StockMovement();
        movement.setProduct(product);
        movement.setStockEntry(savedEntry);
        movement.setMovementType(MovementType.IN);
        movement.setQuantity(request.quantity());
        movement.setReason("RECEIVE");
        movement.setOperationId(UUID.randomUUID().toString());
        movement.setMovedAt(timeService.nowDateTime());
        stockMovementRepository.save(movement);
        putawayTaskService.createForReceivedEntry(savedEntry);

        return StockEntryMapper.toResponse(savedEntry);
    }

    private void applyDefaultLocation(StockEntry entry, Product product) {
        if (entry.getLocation() != null || product.getDefaultLocation() == null) {
            return;
        }
        capacityService.validateCanStore(product.getDefaultLocation(), entry);
        entry.setLocation(product.getDefaultLocation());
    }

    @Transactional
    public StockEntryResponse receiveByBarcode(ReceiveStockByBarcodeRequest request) {
        Product product = productRepository.findByBarcode(request.barcode())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found for barcode: " + request.barcode()));

        ReceiveStockRequest receiveRequest = new ReceiveStockRequest(
                product.getId(),
                request.batchNo(),
                request.quantity(),
                request.expiryDate(),
                request.receivedDate(),
                request.supplier(),
                request.purchasePrice()
        );
        return receive(receiveRequest);
    }

    public Page<StockEntryResponse> getEntries(Long productId, Long supplierId, Long locationId, BatchStatus status, Pageable pageable) {
        return stockEntryRepository.searchEntries(productId, supplierId, locationId, status, pageable)
                .map(StockEntryMapper::toResponse);
    }

    @Transactional
    public void deleteEntry(Long stockEntryId) {
        StockEntry entry = stockEntryRepository.findById(stockEntryId)
                .orElseThrow(() -> new ResourceNotFoundException("Stock entry not found: " + stockEntryId));

        if (stockMovementRepository.existsByStockEntryId(stockEntryId)) {
            throw new ConflictException("Cannot delete stock entry with movements: " + stockEntryId);
        }

        stockEntryRepository.delete(entry);
    }

    @Transactional
    public IssueStockResponse issue(IssueStockRequest request, String idempotencyKey) {
        String normalizedKey = normalizeIdempotencyKey(idempotencyKey);
        String requestHash = hashIssueRequest(request);

        IdempotencyRecord idempotencyRecord = findOrCreateIssueRecord(normalizedKey, "STOCK_ISSUE", requestHash);
        if (IdempotencyRecord.STATUS_COMPLETED.equals(idempotencyRecord.getStatus())) {
            validateIdempotentRequest(idempotencyRecord, "STOCK_ISSUE", requestHash);
            return toIssueResponse(idempotencyRecord);
        }

        IssueStockResponse response = executeIssue(request);
        completeIssueRecord(idempotencyRecord, response);
        return response;
    }

    @Transactional
    public IssueStockResponse issue(IssueStockRequest request) {
        return executeIssue(request);
    }


    @Transactional
    public IssueStockResponse issueByBatch(IssueStockByBatchRequest request, String idempotencyKey) {
        String normalizedKey = normalizeIdempotencyKey(idempotencyKey);
        String requestHash = hashIssueByBatchRequest(request);
        IdempotencyRecord idempotencyRecord = findOrCreateIssueRecord(normalizedKey, "STOCK_ISSUE_BATCH", requestHash);
        if (IdempotencyRecord.STATUS_COMPLETED.equals(idempotencyRecord.getStatus())) {
            validateIdempotentRequest(idempotencyRecord, "STOCK_ISSUE_BATCH", requestHash);
            return toIssueResponse(idempotencyRecord);
        }

        Product product = productRepository.findByBarcode(request.barcode())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found for barcode: " + request.barcode()));
        StockEntry entry = stockEntryRepository.findByProductIdAndBatchNo(product.getId(), request.batchNo())
                .orElseThrow(() -> new ResourceNotFoundException("Stock entry not found for barcode/batchNo: " + request.barcode() + "/" + request.batchNo()));


        validateIssuableEntry(entry);
        int available = entry.getQuantityAvailable();
        if (available < request.quantity()) {
            throw new InsufficientStockException("Insufficient stock for batch " + request.batchNo() + ". Requested=" + request.quantity() + ", available=" + available);
        }

        String operationId = normalizedKey;
        int current = entry.getQuantityCurrent() == null ? 0 : entry.getQuantityCurrent();
        entry.setQuantityCurrent(current - request.quantity());
        if (entry.getQuantityCurrent() == 0) {
            entry.setStatus(BatchStatus.DISPOSED);
        }

        StockMovement movement = new StockMovement();
        movement.setProduct(product);
        movement.setStockEntry(entry);
        movement.setMovementType(MovementType.OUT);
        movement.setQuantity(request.quantity());
        movement.setReason(issueReason(request.reason()));
        movement.setOperationId(operationId);
        movement.setMovedAt(timeService.nowDateTime());
        stockMovementRepository.save(movement);

        int remainingProductQuantity = stockEntryRepository
                .findByProductIdOrderByExpiryDateAscReceivedDateAscIdAsc(product.getId())
                .stream()
                .map(StockEntry::getQuantityCurrent)
                .filter(q -> q != null && q > 0)
                .mapToInt(Integer::intValue)
                .sum();

        IssueStockResponse response = new IssueStockResponse(
                operationId,
                product.getId(),
                request.quantity(),
                request.quantity(),
                remainingProductQuantity
        );
        completeIssueRecord(idempotencyRecord, response);
        return response;
    }

    @Transactional
    public IssueStockResponse issueByBarcode(IssueStockByBarcodeRequest request, String idempotencyKey) {
        Product product = productRepository.findByBarcode(request.barcode())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found for barcode: " + request.barcode()));

        IssueStockRequest issueRequest = new IssueStockRequest(product.getId(), request.quantity(), request.reason());
        return issue(issueRequest, idempotencyKey);
    }

    @Transactional
    public StockMovementResponse disposeEntry(Long stockEntryId, DisposeStockEntryRequest request) {
        StockEntry entry = stockEntryRepository.findById(stockEntryId)
                .orElseThrow(() -> new ResourceNotFoundException("Stock entry not found: " + stockEntryId));

        int current = entry.getQuantityCurrent() == null ? 0 : entry.getQuantityCurrent();
        int reserved = entry.getQuantityReserved() == null ? 0 : entry.getQuantityReserved();

        if (current <= 0) {
            throw new BadRequestException("Stock entry has no quantity to dispose: " + stockEntryId);
        }
        if (reserved > 0) {
            throw new ConflictException("Cannot dispose reserved stock entry: " + stockEntryId);
        }
        if (!entry.getExpiryDate().isBefore(timeService.nowDate())) {
            throw new BadRequestException("Only expired stock entries can be disposed: " + stockEntryId);
        }

        entry.setQuantityCurrent(0);
        entry.setQuantityReserved(0);
        entry.setStatus(BatchStatus.DISPOSED);

        StockMovement movement = new StockMovement();
        movement.setProduct(entry.getProduct());
        movement.setStockEntry(entry);
        movement.setMovementType(MovementType.DISPOSAL);
        movement.setQuantity(current);
        movement.setReason(disposalReason(request));
        movement.setOperationId(UUID.randomUUID().toString());
        movement.setMovedAt(timeService.nowDateTime());

        return StockMovementMapper.toResponse(stockMovementRepository.save(movement));
    }

    @Transactional
    public StockEntryResponse moveEntry(Long stockEntryId, MoveStockEntryLocationRequest request) {
        StockEntry entry = stockEntryRepository.findById(stockEntryId)
                .orElseThrow(() -> new ResourceNotFoundException("Stock entry not found: " + stockEntryId));
        WarehouseLocation location = locationRepository.findById(request.locationId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse location not found: " + request.locationId()));

        capacityService.validateCanStore(location, entry);
        entry.setLocation(location);

        StockMovement movement = new StockMovement();
        movement.setProduct(entry.getProduct());
        movement.setStockEntry(entry);
        movement.setMovementType(MovementType.TRANSFER);
        movement.setQuantity(0);
        movement.setReason(request.reason() == null || request.reason().isBlank()
                ? "TRANSFER:" + location.getCode()
                : "TRANSFER:" + request.reason().trim());
        movement.setOperationId(UUID.randomUUID().toString());
        movement.setMovedAt(timeService.nowDateTime());
        stockMovementRepository.save(movement);
        putawayTaskService.completeOpenTasksForEntry(entry, location, null, "Completed by stock transfer");

        return StockEntryMapper.toResponse(entry);
    }

    private IssueStockResponse executeIssue(IssueStockRequest request) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + request.productId()));

        List<StockEntry> fifoEntries = stockEntryRepository.findFifoEntriesForUpdate(request.productId(), timeService.nowDate());
        int quantityToIssue = request.quantity();
        int remainingToIssue = quantityToIssue;
        String operationId = UUID.randomUUID().toString();

        for (StockEntry entry : fifoEntries) {
            if (remainingToIssue == 0) {
                break;
            }

            validateIssuableEntry(entry);
            int available = entry.getQuantityAvailable();
            if (available <= 0) {
                continue;
            }

            int taken = Math.min(available, remainingToIssue);
            int current = entry.getQuantityCurrent() == null ? 0 : entry.getQuantityCurrent();
            entry.setQuantityCurrent(current - taken);
            if (entry.getQuantityCurrent() == 0) {
                entry.setStatus(BatchStatus.DISPOSED);
            }

            StockMovement movement = new StockMovement();
            movement.setProduct(product);
            movement.setStockEntry(entry);
            movement.setMovementType(MovementType.OUT);
            movement.setQuantity(taken);
            movement.setReason(issueReason(request.reason()));
            movement.setOperationId(operationId);
            movement.setMovedAt(timeService.nowDateTime());
            stockMovementRepository.save(movement);

            remainingToIssue -= taken;
        }

        if (remainingToIssue > 0) {
            int issued = quantityToIssue - remainingToIssue;
            throw new InsufficientStockException(
                    "Insufficient stock for product " + product.getId() + ". Requested=" + quantityToIssue + ", issued=" + issued
            );
        }

        int remainingProductQuantity = stockEntryRepository
                .findByProductIdOrderByExpiryDateAscReceivedDateAscIdAsc(product.getId())
                .stream()
                .map(StockEntry::getQuantityCurrent)
                .filter(q -> q != null && q > 0)
                .mapToInt(Integer::intValue)
                .sum();

        return new IssueStockResponse(
                operationId,
                product.getId(),
                quantityToIssue,
                quantityToIssue,
                remainingProductQuantity
        );
    }

    public List<StockMovementResponse> getMovements(Long productId) {
        List<StockMovement> movements = (productId == null)
                ? stockMovementRepository.findAll().stream()
                    .sorted(Comparator.comparing(StockMovement::getMovedAt).reversed())
                    .toList()
                : stockMovementRepository.findByProductIdOrderByMovedAtDesc(productId);

        return movements.stream()
                .map(StockMovementMapper::toResponse)
                .toList();
    }

    public Page<StockMovementResponse> getMovements(Long productId, Pageable pageable) {
        Page<StockMovement> movements = (productId == null)
                ? stockMovementRepository.findAll(pageable)
                : stockMovementRepository.findByProductId(productId, pageable);

        return movements.map(StockMovementMapper::toResponse);
    }


    public List<StockEntryTimelineEventResponse> getEntryTimeline(Long stockEntryId) {
        StockEntry entry = stockEntryRepository.findById(stockEntryId)
                .orElseThrow(() -> new ResourceNotFoundException("Stock entry not found: " + stockEntryId));

        List<StockEntryTimelineEventResponse> movementEvents = stockMovementRepository
                .findByStockEntryIdOrderByMovedAtAscIdAsc(stockEntryId)
                .stream()
                .map(this::toTimelineEvent)
                .toList();

        List<StockEntryTimelineEventResponse> reservationEvents = reservationRepository
                .findByStockEntryIdOrderByCreatedAtAscIdAsc(stockEntryId)
                .stream()
                .map(this::toTimelineEvent)
                .toList();

        return java.util.stream.Stream.concat(movementEvents.stream(), reservationEvents.stream())
                .sorted(Comparator
                        .comparing(StockEntryTimelineEventResponse::eventAt, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(StockEntryTimelineEventResponse::sourceType)
                        .thenComparing(StockEntryTimelineEventResponse::sourceId, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    private StockEntryTimelineEventResponse toTimelineEvent(StockMovement movement) {
        return new StockEntryTimelineEventResponse(
                movement.getMovedAt(),
                timelineType(movement.getMovementType()),
                "STOCK_MOVEMENT",
                movement.getId(),
                movement.getQuantity(),
                timelineDescription(movement),
                null,
                movement.getReason(),
                movement.getOperationId()
        );
    }

    private StockEntryTimelineEventResponse toTimelineEvent(CustomerOrderReservation reservation) {
        String orderNo = reservation.getOrder() == null ? null : reservation.getOrder().getOrderNo();
        return new StockEntryTimelineEventResponse(
                reservation.getCreatedAt(),
                "RESERVATION_CREATED",
                "CUSTOMER_ORDER_RESERVATION",
                reservation.getId(),
                reservation.getQuantity(),
                orderNo == null ? "Reservation created" : "Reservation created for order " + orderNo,
                orderNo,
                null,
                null
        );
    }

    private String timelineType(MovementType movementType) {
        return switch (movementType) {
            case IN -> "RECEIVE";
            case OUT -> "ISSUE";
            case TRANSFER -> "TRANSFER";
            case RETURN -> "RETURN";
            case DISPOSAL -> "DISPOSAL";
            case ADJUSTMENT -> "ADJUSTMENT";
        };
    }

    private String timelineDescription(StockMovement movement) {
        return switch (movement.getMovementType()) {
            case IN -> "Stock received";
            case OUT -> "Stock issued";
            case TRANSFER -> "Stock transferred";
            case RETURN -> "Customer return";
            case DISPOSAL -> "Stock disposed";
            case ADJUSTMENT -> "Stock adjusted";
        };
    }
    public Page<StockMovementResponse> searchMovements(Long productId,
                                                       Long stockEntryId,
                                                       MovementType movementType,
                                                       LocalDateTime movedFrom,
                                                       LocalDateTime movedTo,
                                                       String reason,
                                                       Pageable pageable) {
        String normalizedReason = reason == null || reason.isBlank() ? null : reason.trim();
        return stockMovementRepository.searchMovements(
                productId,
                stockEntryId,
                movementType,
                movedFrom,
                movedTo,
                normalizedReason,
                pageable
        ).map(StockMovementMapper::toResponse);
    }

    private Supplier findOrCreateSupplier(String supplierName) {
        return supplierResolverService.findOrCreateByName(supplierName);
    }

    private void validateIssuableEntry(StockEntry entry) {
        if (entry.getExpiryDate().isBefore(timeService.nowDate())) {
            throw new ConflictException("Cannot issue expired stock entry: " + entry.getId());
        }
        if (entry.getStatus() != BatchStatus.ACTIVE && entry.getStatus() != BatchStatus.RESERVED) {
            throw new ConflictException("Cannot issue stock entry with status " + entry.getStatus() + ": " + entry.getId());
        }
    }

    private String issueReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return "ISSUE";
        }
        return reason.trim();
    }

    private String disposalReason(DisposeStockEntryRequest request) {
        String reason = request == null ? null : request.reason();
        if (reason == null || reason.isBlank()) {
            return "DISPOSAL:EXPIRED_STOCK";
        }
        return "DISPOSAL:" + reason.trim();
    }

    private IdempotencyRecord findOrCreateIssueRecord(String idempotencyKey, String operationType, String requestHash) {
        return idempotencyRecordRepository.findByIdempotencyKey(idempotencyKey)
                .map(existing -> {
                    validateIdempotentRequest(existing, operationType, requestHash);
                    if (!IdempotencyRecord.STATUS_COMPLETED.equals(existing.getStatus())) {
                        throw new ConflictException("Idempotency key is already being processed: " + idempotencyKey);
                    }
                    return existing;
                })
                .orElseGet(() -> createIssueRecord(idempotencyKey, operationType, requestHash));
    }

    private IdempotencyRecord createIssueRecord(String idempotencyKey, String operationType, String requestHash) {
        IdempotencyRecord record = new IdempotencyRecord();
        record.setIdempotencyKey(idempotencyKey);
        record.setOperationType(operationType);
        record.setRequestHash(requestHash);
        record.setStatus(IdempotencyRecord.STATUS_PROCESSING);
        record.setExpiresAt(timeService.nowDateTime().plusHours(24));

        try {
            return idempotencyRecordRepository.saveAndFlush(record);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Idempotency key is already being processed: " + idempotencyKey);
        }
    }

    private void completeIssueRecord(IdempotencyRecord record, IssueStockResponse response) {
        record.setOperationId(response.operationId());
        record.setProductId(response.productId());
        record.setRequestedQuantity(response.requestedQuantity());
        record.setIssuedQuantity(response.issuedQuantity());
        record.setRemainingQuantity(response.remainingQuantity());
        record.setStatus(IdempotencyRecord.STATUS_COMPLETED);
    }

    private void validateIdempotentRequest(IdempotencyRecord record, String operationType, String requestHash) {
        if (!operationType.equals(record.getOperationType())) {
            throw new ConflictException("Idempotency-Key was already used for a different operation");
        }
        if (!record.getRequestHash().equals(requestHash)) {
            throw new ConflictException("Idempotency-Key was already used for a different request");
        }
    }

    private IssueStockResponse toIssueResponse(IdempotencyRecord record) {
        return new IssueStockResponse(
                record.getOperationId(),
                record.getProductId(),
                record.getRequestedQuantity(),
                record.getIssuedQuantity(),
                record.getRemainingQuantity()
        );
    }

    private String normalizeIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BadRequestException("Idempotency-Key header is required");
        }

        String normalized = idempotencyKey.trim();
        if (normalized.length() > 100) {
            throw new BadRequestException("Idempotency-Key must not exceed 100 characters");
        }
        return normalized;
    }

    private String hashIssueRequest(IssueStockRequest request) {
        String payload = request.productId() + "|" + request.quantity() + "|" + (request.reason() == null ? "" : request.reason());
        return hash(payload);
    }

    private String hashIssueByBatchRequest(IssueStockByBatchRequest request) {
        String payload = request.barcode() + "|" + request.batchNo() + "|" + request.quantity() + "|"
                + (request.reason() == null ? "" : request.reason());
        return hash(payload);
    }

    private String hash(String payload) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm is not available", ex);
        }
    }
}
