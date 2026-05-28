package com.project.warehouse.shared.integrations.dataexchange.application;

import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.catalog.category.domain.Category;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.catalog.product.domain.UnitType;
import com.project.warehouse.alert.infrastructure.AlertRepository;
import com.project.warehouse.catalog.category.infrastructure.CategoryRepository;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.stock.application.StockService;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import com.project.warehouse.stock.infrastructure.StockMovementRepository;
import com.project.warehouse.stock.dto.ReceiveStockRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class DataExchangeService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final StockEntryRepository stockEntryRepository;
    private final StockMovementRepository stockMovementRepository;
    private final AlertRepository alertRepository;
    private final StockService stockService;

    public DataExchangeService(ProductRepository productRepository,
                               CategoryRepository categoryRepository,
                               StockEntryRepository stockEntryRepository,
                               StockMovementRepository stockMovementRepository,
                               AlertRepository alertRepository,
                               StockService stockService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.stockEntryRepository = stockEntryRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.alertRepository = alertRepository;
        this.stockService = stockService;
    }

    @Transactional
    public int importProducts(MultipartFile file) {
        List<String[]> rows = readCsv(file);
        int imported = 0;

        for (int i = 0; i < rows.size(); i++) {
            String[] row = rows.get(i);
            if (isHeader(row, "name")) {
                continue;
            }
            if (row.length < 7) {
                throw new BadRequestException("Invalid products CSV row " + (i + 1));
            }

            String name = required(row[0], "name", i);
            String categoryCode = required(row[1], "categoryCode", i);
            String categoryName = required(row[2], "categoryName", i);
            UnitType unit = UnitType.valueOf(required(row[3], "unit", i).toUpperCase());
            String barcode = required(row[4], "barcode", i);
            int minStockLevel = parseInt(row[5], "minStockLevel", i);
            boolean active = Boolean.parseBoolean(row[6].trim());

            if (productRepository.existsByBarcode(barcode)) {
                continue;
            }

            Category category = categoryRepository.findByCode(categoryCode)
                    .orElseGet(() -> {
                        Category newCategory = new Category();
                        newCategory.setCode(categoryCode);
                        newCategory.setName(categoryName);
                        return categoryRepository.save(newCategory);
                    });

            Product product = new Product();
            product.setName(name);
            product.setCategory(category);
            product.setUnit(unit);
            product.setBarcode(barcode);
            product.setMinStockLevel(minStockLevel);
            product.setActive(active);
            productRepository.save(product);
            imported++;
        }

        return imported;
    }

    @Transactional
    public int importDeliveries(MultipartFile file) {
        List<String[]> rows = readCsv(file);
        int imported = 0;

        for (int i = 0; i < rows.size(); i++) {
            String[] row = rows.get(i);
            if (isHeader(row, "invoiceNo")) {
                throw new BadRequestException("This is an invoice CSV. Use invoice import endpoint: /api/invoices/import");
            }
            if (isHeader(row, "barcode")) {
                continue;
            }
            if (row.length < 7) {
                throw new BadRequestException("Invalid deliveries CSV row " + (i + 1));
            }

            String barcode = required(row[0], "barcode", i);
            int rowNumber = i + 1;
            Product product = productRepository.findByBarcode(barcode)
                    .orElseThrow(() -> new BadRequestException("Product not found for barcode in row " + rowNumber + ": " + barcode));

            String batchNo = emptyToNull(row[1]);
            if (batchNo != null && stockEntryRepository.existsByProductIdAndBatchNo(product.getId(), batchNo)) {
                continue;
            }

            ReceiveStockRequest request = new ReceiveStockRequest(
                    product.getId(),
                    batchNo,
                    parseInt(row[2], "quantity", i),
                    LocalDate.parse(required(row[3], "expiryDate", i)),
                    emptyToNull(row[4]) == null ? null : LocalDate.parse(row[4].trim()),
                    emptyToNull(row[5]),
                    new BigDecimal(required(row[6], "purchasePrice", i))
            );
            stockService.receive(request);
            imported++;
        }

        return imported;
    }

    @Transactional(readOnly = true)
    public String exportStock() {
        StringBuilder csv = new StringBuilder("productName,barcode,batchNo,quantityInitial,quantityCurrent,quantityReserved,quantityAvailable,expiryDate,receivedDate,supplier,purchasePrice\n");
        stockEntryRepository.findAllWithProductAndCategory().forEach(entry -> csv.append(csvRow(
                entry.getProduct().getName(),
                entry.getProduct().getBarcode(),
                entry.getBatchNo(),
                entry.getQuantityInitial(),
                entry.getQuantityCurrent(),
                entry.getQuantityReserved(),
                entry.getQuantityAvailable(),
                entry.getExpiryDate(),
                entry.getReceivedDate(),
                entry.getSupplier(),
                entry.getPurchasePrice()
        )));
        return csv.toString();
    }

    @Transactional(readOnly = true)
    public String exportStockValue() {
        StringBuilder csv = new StringBuilder("categoryCode,categoryName,totalValue\n");
        stockEntryRepository.findAllWithProductAndCategory().stream()
                .filter(entry -> entry.getQuantityCurrent() != null && entry.getQuantityCurrent() > 0)
                .collect(java.util.stream.Collectors.groupingBy(
                        entry -> entry.getProduct().getCategory().getCode() + "|" + entry.getProduct().getCategory().getName(),
                        java.util.stream.Collectors.reducing(
                                BigDecimal.ZERO,
                                entry -> entry.getPurchasePrice().multiply(BigDecimal.valueOf(entry.getQuantityCurrent())),
                                BigDecimal::add
                        )
                ))
                .forEach((key, value) -> {
                    String[] category = key.split("\\|", 2);
                    csv.append(csvRow(category[0], category.length > 1 ? category[1] : "", value));
                });
        return csv.toString();
    }

    @Transactional(readOnly = true)
    public String exportAlerts() {
        StringBuilder csv = new StringBuilder("id,productId,stockEntryId,alertType,acknowledged,acknowledgedBy,acknowledgedAt,createdAt\n");
        alertRepository.findAll().forEach(alert -> csv.append(csvRow(
                alert.getId(),
                alert.getProduct() == null ? null : alert.getProduct().getId(),
                alert.getStockEntry() == null ? null : alert.getStockEntry().getId(),
                alert.getAlertType(),
                alert.getAcknowledged(),
                alert.getAcknowledgedBy(),
                alert.getAcknowledgedAt(),
                alert.getCreatedAt()
        )));
        return csv.toString();
    }

    @Transactional(readOnly = true)
    public String exportMovements() {
        StringBuilder csv = new StringBuilder("id,productId,stockEntryId,movementType,quantity,movedAt,reason,operationId\n");
        stockMovementRepository.findAll().forEach(movement -> csv.append(csvRow(
                movement.getId(),
                movement.getProduct() == null ? null : movement.getProduct().getId(),
                movement.getStockEntry() == null ? null : movement.getStockEntry().getId(),
                movement.getMovementType(),
                movement.getQuantity(),
                movement.getMovedAt(),
                movement.getReason(),
                movement.getOperationId()
        )));
        return csv.toString();
    }

    private List<String[]> readCsv(MultipartFile file) {
        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);
            List<String[]> rows = new ArrayList<>();
            for (String line : content.split("\\R")) {
                if (!line.isBlank()) {
                    rows.add(parseCsvLine(line));
                }
            }
            return rows;
        } catch (IOException ex) {
            throw new BadRequestException("Cannot read CSV file");
        }
    }

    private String[] parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (c == ',' && !quoted) {
                values.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }

        values.add(current.toString().trim());
        return values.toArray(String[]::new);
    }

    private String csvRow(Object... values) {
        StringBuilder row = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                row.append(',');
            }
            row.append(csvValue(values[i]));
        }
        row.append('\n');
        return row.toString();
    }

    private String csvValue(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        if (text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    private boolean isHeader(String[] row, String firstColumnName) {
        return row.length > 0 && firstColumnName.equalsIgnoreCase(row[0].trim());
    }

    private String required(String value, String field, int rowIndex) {
        String normalized = emptyToNull(value);
        if (normalized == null) {
            throw new BadRequestException("Missing " + field + " in CSV row " + (rowIndex + 1));
        }
        return normalized;
    }

    private String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private int parseInt(String value, String field, int rowIndex) {
        try {
            return Integer.parseInt(required(value, field, rowIndex));
        } catch (NumberFormatException ex) {
            throw new BadRequestException("Invalid " + field + " in CSV row " + (rowIndex + 1));
        }
    }
}
