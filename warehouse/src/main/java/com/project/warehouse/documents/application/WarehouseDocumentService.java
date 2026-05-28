package com.project.warehouse.documents.application;

import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.documents.dto.CreateWarehouseDocumentItemRequest;
import com.project.warehouse.documents.dto.CreateWarehouseDocumentRequest;
import com.project.warehouse.stock.application.StockService;
import com.project.warehouse.stock.dto.IssueStockByBatchRequest;
import com.project.warehouse.stock.dto.IssueStockRequest;
import com.project.warehouse.stock.dto.MoveStockEntryLocationRequest;
import com.project.warehouse.stock.dto.ReceiveStockRequest;
import com.project.warehouse.stock.dto.StockEntryResponse;
import com.project.warehouse.documents.dto.WarehouseDocumentItemResponse;
import com.project.warehouse.documents.dto.WarehouseDocumentResponse;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.documents.domain.WarehouseDocument;
import com.project.warehouse.documents.domain.WarehouseDocumentItem;
import com.project.warehouse.documents.domain.WarehouseDocumentStatus;
import com.project.warehouse.documents.domain.WarehouseDocumentType;
import com.project.warehouse.location.domain.WarehouseLocation;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import com.project.warehouse.documents.infrastructure.WarehouseDocumentRepository;
import com.project.warehouse.location.infrastructure.WarehouseLocationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class WarehouseDocumentService {

    private static final DateTimeFormatter DOCUMENT_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final WarehouseDocumentRepository documentRepository;
    private final ProductRepository productRepository;
    private final StockEntryRepository stockEntryRepository;
    private final WarehouseLocationRepository locationRepository;
    private final StockService stockService;
    private final TimeService timeService;

    public WarehouseDocumentService(WarehouseDocumentRepository documentRepository,
                                    ProductRepository productRepository,
                                    StockEntryRepository stockEntryRepository,
                                    WarehouseLocationRepository locationRepository,
                                    StockService stockService,
                                    TimeService timeService) {
        this.documentRepository = documentRepository;
        this.productRepository = productRepository;
        this.stockEntryRepository = stockEntryRepository;
        this.locationRepository = locationRepository;
        this.stockService = stockService;
        this.timeService = timeService;
    }

    @Transactional
    public WarehouseDocumentResponse create(CreateWarehouseDocumentRequest request) {
        WarehouseDocument document = new WarehouseDocument();
        document.setDocumentNo(generateDocumentNo(request.type()));
        document.setType(request.type());
        document.setStatus(WarehouseDocumentStatus.DRAFT);
        document.setIssuedAt(timeService.nowDateTime());
        document.setCounterparty(blankToNull(request.counterparty()));
        document.setNotes(blankToNull(request.notes()));
        document.setSourceLocation(resolveLocation(request.sourceLocationId()));
        document.setTargetLocation(resolveLocation(request.targetLocationId()));

        for (CreateWarehouseDocumentItemRequest itemRequest : request.items()) {
            document.addItem(toItem(document, itemRequest));
        }

        return toResponse(documentRepository.save(document));
    }

    public Page<WarehouseDocumentResponse> getDocuments(WarehouseDocumentType type, WarehouseDocumentStatus status, Pageable pageable) {
        return documentRepository.findByFilters(type, status, pageable).map(this::toResponse);
    }

    public WarehouseDocumentResponse getById(Long id) {
        return toResponse(findDocument(id));
    }

    @Transactional
    public WarehouseDocumentResponse complete(Long id) {
        WarehouseDocument document = findDocument(id);
        if (document.getStatus() != WarehouseDocumentStatus.DRAFT) {
            throw new ConflictException("Only DRAFT warehouse documents can be completed");
        }

        switch (document.getType()) {
            case PZ, PW -> completeReceipt(document);
            case WZ, RW -> completeIssue(document);
            case MM -> completeTransfer(document);
        }

        document.setStatus(WarehouseDocumentStatus.COMPLETED);
        document.setCompletedAt(timeService.nowDateTime());
        return toResponse(document);
    }

    @Transactional
    public WarehouseDocumentResponse cancel(Long id) {
        WarehouseDocument document = findDocument(id);
        if (document.getStatus() == WarehouseDocumentStatus.COMPLETED) {
            throw new ConflictException("Completed warehouse documents cannot be cancelled");
        }
        document.setStatus(WarehouseDocumentStatus.CANCELLED);
        return toResponse(document);
    }

    public byte[] generatePdf(Long id) {
        WarehouseDocument document = findDocument(id);
        List<String> lines = new ArrayList<>();
        lines.add("Warehouse document " + document.getDocumentNo());
        lines.add("Type: " + document.getType());
        lines.add("Status: " + document.getStatus());
        lines.add("Issued: " + document.getIssuedAt());
        lines.add("Completed: " + (document.getCompletedAt() == null ? "-" : document.getCompletedAt()));
        lines.add("Counterparty: " + nullToDash(document.getCounterparty()));
        lines.add("Source location: " + locationCode(document.getSourceLocation()));
        lines.add("Target location: " + locationCode(document.getTargetLocation()));
        lines.add("Items:");
        for (WarehouseDocumentItem item : document.getItems()) {
            lines.add(item.getProduct().getName() + " | qty " + item.getQuantity()
                    + " | batch " + nullToDash(item.getBatchNo())
                    + " | entry " + (item.getStockEntry() == null ? "-" : item.getStockEntry().getId()));
        }
        return simplePdf(lines);
    }

    private void completeReceipt(WarehouseDocument document) {
        for (WarehouseDocumentItem item : document.getItems()) {
            if (item.getExpiryDate() == null) {
                throw new BadRequestException("expiryDate is required for " + document.getType() + " item: " + item.getId());
            }
            StockEntryResponse received = stockService.receive(new ReceiveStockRequest(
                    item.getProduct().getId(),
                    item.getBatchNo(),
                    item.getQuantity(),
                    item.getExpiryDate(),
                    LocalDate.from(document.getIssuedAt()),
                    document.getCounterparty(),
                    item.getPurchasePrice() == null ? BigDecimal.ZERO : item.getPurchasePrice()
            ));
            Long targetLocationId = item.getTargetLocation() == null
                    ? (document.getTargetLocation() == null ? null : document.getTargetLocation().getId())
                    : item.getTargetLocation().getId();
            if (targetLocationId != null) {
                stockService.moveEntry(received.id(), new MoveStockEntryLocationRequest(
                        targetLocationId,
                        document.getType() + ":" + document.getDocumentNo()
                ));
            }
        }
    }

    private void completeIssue(WarehouseDocument document) {
        for (WarehouseDocumentItem item : document.getItems()) {
            String batchNo = item.getStockEntry() == null ? item.getBatchNo() : item.getStockEntry().getBatchNo();
            if (batchNo != null && !batchNo.isBlank()) {
                stockService.issueByBatch(new IssueStockByBatchRequest(
                        item.getProduct().getBarcode(),
                        batchNo,
                        item.getQuantity(),
                        document.getType() + ":" + document.getDocumentNo()
                ), document.getDocumentNo() + "-" + item.getId());
                continue;
            }

            stockService.issue(new IssueStockRequest(
                    item.getProduct().getId(),
                    item.getQuantity(),
                    document.getType() + ":" + document.getDocumentNo()
            ));
        }
    }

    private void completeTransfer(WarehouseDocument document) {
        for (WarehouseDocumentItem item : document.getItems()) {
            Long stockEntryId = item.getStockEntry() == null ? null : item.getStockEntry().getId();
            Long targetLocationId = item.getTargetLocation() == null
                    ? (document.getTargetLocation() == null ? null : document.getTargetLocation().getId())
                    : item.getTargetLocation().getId();
            if (stockEntryId == null) {
                throw new BadRequestException("stockEntryId is required for MM item: " + item.getId());
            }
            if (targetLocationId == null) {
                throw new BadRequestException("targetLocationId is required for MM item: " + item.getId());
            }
            stockService.moveEntry(stockEntryId, new MoveStockEntryLocationRequest(
                    targetLocationId,
                    "MM:" + document.getDocumentNo()
            ));
        }
    }

    private WarehouseDocumentItem toItem(WarehouseDocument document, CreateWarehouseDocumentItemRequest request) {
        StockEntry stockEntry = request.stockEntryId() == null ? null : stockEntryRepository.findById(request.stockEntryId())
                .orElseThrow(() -> new ResourceNotFoundException("Stock entry not found: " + request.stockEntryId()));
        Product product = stockEntry != null && request.productId() == null && blankToNull(request.barcode()) == null
                ? stockEntry.getProduct()
                : resolveProduct(request.productId(), request.barcode());
        if (stockEntry != null && !stockEntry.getProduct().getId().equals(product.getId())) {
            throw new BadRequestException("stockEntryId does not match productId/barcode for document item");
        }

        WarehouseDocumentItem item = new WarehouseDocumentItem();
        item.setDocument(document);
        item.setProduct(product);
        item.setStockEntry(stockEntry);
        item.setBarcode(blankToNull(request.barcode()) == null ? product.getBarcode() : request.barcode().trim());
        item.setBatchNo(blankToNull(request.batchNo()));
        item.setQuantity(request.quantity());
        item.setExpiryDate(request.expiryDate());
        item.setPurchasePrice(request.purchasePrice());
        item.setSourceLocation(resolveLocation(request.sourceLocationId()));
        item.setTargetLocation(resolveLocation(request.targetLocationId()));
        return item;
    }

    private Product resolveProduct(Long productId, String barcode) {
        if (productId != null) {
            return productRepository.findById(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + productId));
        }
        String normalizedBarcode = blankToNull(barcode);
        if (normalizedBarcode == null) {
            throw new BadRequestException("productId or barcode is required for warehouse document item");
        }
        return productRepository.findByBarcode(normalizedBarcode)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found for barcode: " + normalizedBarcode));
    }

    private WarehouseLocation resolveLocation(Long locationId) {
        return locationId == null ? null : locationRepository.findById(locationId)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse location not found: " + locationId));
    }

    private WarehouseDocument findDocument(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse document not found: " + id));
    }

    private WarehouseDocumentResponse toResponse(WarehouseDocument document) {
        return new WarehouseDocumentResponse(
                document.getId(),
                document.getDocumentNo(),
                document.getType(),
                document.getStatus(),
                document.getIssuedAt(),
                document.getCompletedAt(),
                document.getCounterparty(),
                document.getSourceLocation() == null ? null : document.getSourceLocation().getId(),
                document.getSourceLocation() == null ? null : document.getSourceLocation().getCode(),
                document.getTargetLocation() == null ? null : document.getTargetLocation().getId(),
                document.getTargetLocation() == null ? null : document.getTargetLocation().getCode(),
                document.getNotes(),
                document.getItems().stream().map(this::toResponse).toList(),
                document.getCreatedAt()
        );
    }

    private WarehouseDocumentItemResponse toResponse(WarehouseDocumentItem item) {
        return new WarehouseDocumentItemResponse(
                item.getId(),
                item.getProduct().getId(),
                item.getProduct().getName(),
                item.getBarcode(),
                item.getStockEntry() == null ? null : item.getStockEntry().getId(),
                item.getBatchNo(),
                item.getQuantity(),
                item.getExpiryDate(),
                item.getPurchasePrice(),
                item.getSourceLocation() == null ? null : item.getSourceLocation().getId(),
                item.getSourceLocation() == null ? null : item.getSourceLocation().getCode(),
                item.getTargetLocation() == null ? null : item.getTargetLocation().getId(),
                item.getTargetLocation() == null ? null : item.getTargetLocation().getCode()
        );
    }

    private String generateDocumentNo(WarehouseDocumentType type) {
        return type + "-" + timeService.nowDateTime().format(DOCUMENT_DATE_FORMAT);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String nullToDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private String locationCode(WarehouseLocation location) {
        return location == null ? "-" : location.getCode();
    }

    private byte[] simplePdf(List<String> lines) {
        List<byte[]> objects = new ArrayList<>();
        StringBuilder content = new StringBuilder("BT /F1 12 Tf 50 780 Td 16 TL\n");
        for (String line : lines) {
            content.append('(').append(escapePdf(line)).append(") Tj T*\n");
        }
        content.append("ET");
        byte[] contentBytes = content.toString().getBytes(StandardCharsets.ISO_8859_1);

        objects.add("1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n".getBytes(StandardCharsets.ISO_8859_1));
        objects.add("2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj\n".getBytes(StandardCharsets.ISO_8859_1));
        objects.add("3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >> endobj\n".getBytes(StandardCharsets.ISO_8859_1));
        objects.add("4 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj\n".getBytes(StandardCharsets.ISO_8859_1));
        objects.add(("5 0 obj << /Length " + contentBytes.length + " >> stream\n" + new String(contentBytes, StandardCharsets.ISO_8859_1) + "\nendstream endobj\n").getBytes(StandardCharsets.ISO_8859_1));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writeAscii(out, "%PDF-1.4\n");
        List<Integer> offsets = new ArrayList<>();
        offsets.add(0);
        for (byte[] object : objects) {
            offsets.add(out.size());
            out.writeBytes(object);
        }
        int xrefOffset = out.size();
        writeAscii(out, "xref\n0 " + (objects.size() + 1) + "\n");
        writeAscii(out, "0000000000 65535 f \n");
        for (int i = 1; i < offsets.size(); i++) {
            writeAscii(out, String.format("%010d 00000 n \n", offsets.get(i)));
        }
        writeAscii(out, "trailer << /Size " + (objects.size() + 1) + " /Root 1 0 R >>\nstartxref\n" + xrefOffset + "\n%%EOF");
        return out.toByteArray();
    }

    private void writeAscii(ByteArrayOutputStream out, String value) {
        out.writeBytes(value.getBytes(StandardCharsets.ISO_8859_1));
    }

    private String escapePdf(String value) {
        return value.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }
}