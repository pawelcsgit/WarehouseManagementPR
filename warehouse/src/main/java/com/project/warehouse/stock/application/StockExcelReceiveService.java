package com.project.warehouse.stock.application;

import com.project.warehouse.admin.time.application.TimeService;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.catalog.supplier.application.SupplierResolverService;
import com.project.warehouse.catalog.supplier.domain.Supplier;
import com.project.warehouse.delivery.domain.Delivery;
import com.project.warehouse.delivery.domain.DeliveryItem;
import com.project.warehouse.delivery.domain.DeliveryStatus;
import com.project.warehouse.delivery.infrastructure.DeliveryRepository;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.shared.idempotency.application.IdempotencyService;
import com.project.warehouse.stock.dto.ReceiveStockByBarcodeRequest;
import com.project.warehouse.stock.dto.ReceiveStockExcelImportResultResponse;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class StockExcelReceiveService {

    private static final String SHEET_NAME = "Deliveries";
    private static final String AUTO_DELIVERY_GROUP = "__AUTO__";
    private static final String EAN_13_PATTERN = "\\d{13}";
    private static final DateTimeFormatter DELIVERY_NO_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final Set<String> REQUIRED_COLUMNS = Set.of(
            "batchNo",
            "quantity",
            "expiryDate",
            "supplier",
            "purchasePrice"
    );

    private final StockService stockService;
    private final ProductRepository productRepository;
    private final StockEntryRepository stockEntryRepository;
    private final DeliveryRepository deliveryRepository;
    private final SupplierResolverService supplierResolverService;
    private final TimeService timeService;
    private final IdempotencyService idempotencyService;
    private final DataFormatter dataFormatter = new DataFormatter(Locale.ROOT);

    public StockExcelReceiveService(StockService stockService,
                                    ProductRepository productRepository,
                                    StockEntryRepository stockEntryRepository,
                                    DeliveryRepository deliveryRepository,
                                    SupplierResolverService supplierResolverService,
                                    TimeService timeService,
                                    IdempotencyService idempotencyService) {
        this.stockService = stockService;
        this.productRepository = productRepository;
        this.stockEntryRepository = stockEntryRepository;
        this.deliveryRepository = deliveryRepository;
        this.supplierResolverService = supplierResolverService;
        this.timeService = timeService;
        this.idempotencyService = idempotencyService;
    }

    @Transactional
    public ReceiveStockExcelImportResultResponse importDeliveries(MultipartFile file) {
        return importDeliveriesInternal(file);
    }

    @Transactional
    public ReceiveStockExcelImportResultResponse importDeliveries(MultipartFile file, String idempotencyKey) {
        byte[] fileBytes = readFileBytes(file);
        String fileHash = idempotencyService.hashBytes(fileBytes);
        return idempotencyService.executeRequired(
                "STOCK_RECEIVE_EXCEL",
                idempotencyKey,
                fileHash,
                ReceiveStockExcelImportResultResponse.class,
                () -> importDeliveriesInternal(file)
        );
    }

    private ReceiveStockExcelImportResultResponse importDeliveriesInternal(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Delivery Excel file is required");
        }

        int imported = 0;
        int skipped = 0;
        int rowsRead = 0;

        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = resolveDeliverySheet(workbook);
            Map<String, Integer> headerIndexes = readHeaderIndexes(sheet);
            validateRequiredHeaders(headerIndexes);

            Map<String, List<DeliveryExcelRow>> rowsByDeliveryNo = new LinkedHashMap<>();

            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (isEmptyRow(row)) {
                    continue;
                }

                rowsRead++;
                DeliveryExcelRow deliveryRow = toDeliveryRow(row, headerIndexes, rowIndex);

                if (deliveryRow.batchNo() != null
                        && stockEntryRepository.existsByProductIdAndBatchNo(deliveryRow.product().getId(), deliveryRow.batchNo())) {
                    skipped++;
                    continue;
                }

                rowsByDeliveryNo
                        .computeIfAbsent(deliveryRow.deliveryNoKey(), ignored -> new ArrayList<>())
                        .add(deliveryRow);
            }

            for (List<DeliveryExcelRow> deliveryRows : rowsByDeliveryNo.values()) {
                if (deliveryRows.isEmpty()) {
                    continue;
                }
                createDeliveryAndReceiveStock(deliveryRows);
                imported += deliveryRows.size();
            }
        } catch (IOException ex) {
            throw new BadRequestException("Cannot read delivery Excel file");
        }

        return new ReceiveStockExcelImportResultResponse(imported, skipped, rowsRead);
    }

    private byte[] readFileBytes(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Delivery Excel file is required");
        }
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Cannot read delivery Excel file");
        }
    }

    private void createDeliveryAndReceiveStock(List<DeliveryExcelRow> rows) {
        DeliveryExcelRow header = rows.get(0);
        String deliveryNo = header.deliveryNo() == null ? generateDeliveryNo() : header.deliveryNo();
        if (deliveryRepository.existsByDeliveryNo(deliveryNo)) {
            throw new ConflictException("Delivery already exists: " + deliveryNo);
        }

        Supplier supplier = supplierResolverService.resolveRequired(
                null,
                header.supplierName(),
                header.supplierTaxId(),
                header.supplierEmail(),
                header.supplierPhone()
        );

        Delivery delivery = new Delivery();
        delivery.setDeliveryNo(deliveryNo);
        delivery.setExternalDocumentNo(header.externalDocumentNo());
        delivery.setSupplier(supplier);
        delivery.setSupplierName(header.supplierName());
        delivery.setSupplierTaxId(firstNonBlank(header.supplierTaxId(), supplier.getTaxId()));
        delivery.setSupplierEmail(firstNonBlank(header.supplierEmail(), supplier.getEmail()));
        delivery.setSupplierPhone(firstNonBlank(header.supplierPhone(), supplier.getPhone()));
        delivery.setReceivedDate(header.receivedDate() == null ? timeService.nowDate() : header.receivedDate());
        delivery.setStatus(DeliveryStatus.RECEIVED);
        delivery.setNotes(header.notes());

        for (DeliveryExcelRow row : rows) {
            DeliveryItem item = new DeliveryItem();
            item.setProduct(row.product());
            item.setProductName(row.productName());
            item.setBarcode(row.resolvedBarcode());
            item.setBatchNo(row.batchNo());
            item.setQuantity(row.quantity());
            item.setExpiryDate(row.expiryDate());
            item.setPurchasePrice(row.purchasePrice());
            delivery.addItem(item);

            stockService.receiveByBarcode(new ReceiveStockByBarcodeRequest(
                    row.resolvedBarcode(),
                    row.batchNo(),
                    row.quantity(),
                    row.expiryDate(),
                    row.receivedDate(),
                    row.supplierName(),
                    row.purchasePrice()
            ));
        }

        deliveryRepository.save(delivery);
    }

    private DeliveryExcelRow toDeliveryRow(Row row, Map<String, Integer> headerIndexes, int rowIndex) {
        Product product = resolveProduct(row, headerIndexes, rowIndex);
        String batchNo = requiredText(row, headerIndexes, "batchNo", rowIndex);
        String supplierName = requiredText(row, headerIndexes, "supplier", rowIndex);
        LocalDate receivedDate = optionalDate(row, headerIndexes, "receivedDate", rowIndex);

        return new DeliveryExcelRow(
                optionalText(row, headerIndexes, "deliveryNo"),
                optionalText(row, headerIndexes, "externalDocumentNo"),
                supplierName,
                optionalText(row, headerIndexes, "supplierTaxId"),
                optionalText(row, headerIndexes, "supplierEmail"),
                optionalText(row, headerIndexes, "supplierPhone"),
                receivedDate,
                optionalText(row, headerIndexes, "notes"),
                product,
                resolveBarcode(product, row, headerIndexes, rowIndex),
                firstNonBlank(optionalText(row, headerIndexes, "productName"), product.getName()),
                batchNo,
                requiredPositiveInt(row, headerIndexes, "quantity", rowIndex),
                requiredDate(row, headerIndexes, "expiryDate", rowIndex),
                requiredMoney(row, headerIndexes, "purchasePrice", rowIndex)
        );
    }

    private Product resolveProduct(Row row, Map<String, Integer> headerIndexes, int rowIndex) {
        String barcode = optionalText(row, headerIndexes, "barcode");
        String productName = optionalText(row, headerIndexes, "productName");

        if (barcode != null) {
            if (!barcode.matches(EAN_13_PATTERN)) {
                throw new BadRequestException("Barcode must be a 13-digit EAN-13 code in delivery Excel row "
                        + excelRowNumber(rowIndex) + ": " + barcode);
            }
            return productRepository.findByBarcode(barcode)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found for barcode in Excel row "
                            + excelRowNumber(rowIndex) + ": " + barcode));
        }

        if (productName != null) {
            return productRepository.findFirstByNameIgnoreCaseOrderByIdAsc(productName)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found for name in Excel row "
                            + excelRowNumber(rowIndex) + ": " + productName));
        }

        throw new BadRequestException("barcode or productName is required in delivery Excel row " + excelRowNumber(rowIndex));
    }

    private String resolveBarcode(Product product, Row row, Map<String, Integer> headerIndexes, int rowIndex) {
        String barcode = optionalText(row, headerIndexes, "barcode");
        if (barcode != null) {
            return barcode;
        }
        String productBarcode = product.getBarcode();
        if (productBarcode == null || productBarcode.isBlank()) {
            throw new BadRequestException("Product has no barcode in delivery Excel row "
                    + excelRowNumber(rowIndex) + ": " + product.getName());
        }
        return productBarcode;
    }

    private Sheet resolveDeliverySheet(Workbook workbook) {
        Sheet namedSheet = workbook.getSheet(SHEET_NAME);
        if (namedSheet != null) {
            return namedSheet;
        }
        if (workbook.getNumberOfSheets() == 0) {
            throw new BadRequestException("Delivery Excel file does not contain sheets");
        }
        return workbook.getSheetAt(0);
    }

    private Map<String, Integer> readHeaderIndexes(Sheet sheet) {
        Row header = sheet.getRow(0);
        if (header == null) {
            throw new BadRequestException("Delivery Excel file must contain header row");
        }

        Map<String, Integer> indexes = new LinkedHashMap<>();
        for (Cell cell : header) {
            String canonicalName = canonicalHeader(cellText(cell));
            if (canonicalName != null) {
                indexes.put(canonicalName, cell.getColumnIndex());
            }
        }
        return indexes;
    }

    private void validateRequiredHeaders(Map<String, Integer> headerIndexes) {
        var missing = REQUIRED_COLUMNS.stream()
                .filter(column -> !headerIndexes.containsKey(column))
                .sorted()
                .toList();
        if (!missing.isEmpty()) {
            throw new BadRequestException("Missing required delivery Excel columns: " + String.join(", ", missing));
        }
        if (!headerIndexes.containsKey("barcode") && !headerIndexes.containsKey("productName")) {
            throw new BadRequestException("Missing required delivery Excel column: barcode or productName");
        }
    }

    private String requiredText(Row row, Map<String, Integer> headerIndexes, String column, int rowIndex) {
        String value = optionalText(row, headerIndexes, column);
        if (value == null) {
            throw new BadRequestException("Missing " + column + " in delivery Excel row " + excelRowNumber(rowIndex));
        }
        return value;
    }

    private String optionalText(Row row, Map<String, Integer> headerIndexes, String column) {
        Integer index = headerIndexes.get(column);
        if (index == null) {
            return null;
        }
        String value = cellText(row.getCell(index));
        return value == null || value.isBlank() ? null : value.trim();
    }

    private LocalDate requiredDate(Row row, Map<String, Integer> headerIndexes, String column, int rowIndex) {
        LocalDate value = optionalDate(row, headerIndexes, column, rowIndex);
        if (value == null) {
            throw new BadRequestException("Missing " + column + " in delivery Excel row " + excelRowNumber(rowIndex));
        }
        return value;
    }

    private LocalDate optionalDate(Row row, Map<String, Integer> headerIndexes, String column, int rowIndex) {
        Integer index = headerIndexes.get(column);
        if (index == null) {
            return null;
        }

        Cell cell = row.getCell(index);
        if (cell == null || cell.getCellType() == CellType.BLANK) {
            return null;
        }
        if (DateUtil.isCellDateFormatted(cell)) {
            return cell.getDateCellValue().toInstant()
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate();
        }

        String value = cellText(cell);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (RuntimeException ex) {
            throw new BadRequestException("Invalid " + column + " in delivery Excel row " + excelRowNumber(rowIndex));
        }
    }

    private int requiredPositiveInt(Row row, Map<String, Integer> headerIndexes, String column, int rowIndex) {
        BigDecimal value = requiredDecimal(row, headerIndexes, column, rowIndex);
        try {
            int parsed = value.intValueExact();
            if (parsed <= 0) {
                throw new ArithmeticException();
            }
            return parsed;
        } catch (ArithmeticException ex) {
            throw new BadRequestException("Invalid " + column + " in delivery Excel row " + excelRowNumber(rowIndex));
        }
    }

    private BigDecimal requiredMoney(Row row, Map<String, Integer> headerIndexes, String column, int rowIndex) {
        BigDecimal value = requiredDecimal(row, headerIndexes, column, rowIndex);
        if (value.signum() < 0) {
            throw new BadRequestException("Invalid " + column + " in delivery Excel row " + excelRowNumber(rowIndex));
        }
        return value.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private BigDecimal requiredDecimal(Row row, Map<String, Integer> headerIndexes, String column, int rowIndex) {
        Integer index = headerIndexes.get(column);
        if (index == null) {
            throw new BadRequestException("Missing delivery Excel column: " + column);
        }
        Cell cell = row.getCell(index);
        if (cell == null || cell.getCellType() == CellType.BLANK) {
            throw new BadRequestException("Missing " + column + " in delivery Excel row " + excelRowNumber(rowIndex));
        }
        try {
            if (cell.getCellType() == CellType.NUMERIC || cell.getCellType() == CellType.FORMULA) {
                return BigDecimal.valueOf(cell.getNumericCellValue());
            }
            return new BigDecimal(cellText(cell).replace(',', '.'));
        } catch (RuntimeException ex) {
            throw new BadRequestException("Invalid " + column + " in delivery Excel row " + excelRowNumber(rowIndex));
        }
    }

    private boolean isEmptyRow(Row row) {
        if (row == null) {
            return true;
        }
        for (Cell cell : row) {
            String value = cellText(cell);
            if (value != null && !value.isBlank()) {
                return false;
            }
        }
        return true;
    }

    private String cellText(Cell cell) {
        return cell == null ? null : dataFormatter.formatCellValue(cell).trim();
    }

    private String canonicalHeader(String header) {
        if (header == null || header.isBlank()) {
            return null;
        }
        String normalized = normalizeHeader(header);
        return switch (normalized) {
            case "barcode", "kodkreskowy", "ean", "ean13" -> "barcode";
            case "batchno", "partia", "numerpartii", "nrpartii" -> "batchNo";
            case "quantity", "ilosc", "qty" -> "quantity";
            case "expirydate", "datawaznosci", "waznedo" -> "expiryDate";
            case "receiveddate", "dataprzyjecia", "przyjeto", "deliverydate", "datadostawy" -> "receivedDate";
            case "supplier", "suppliername", "dostawca", "nazwadostawcy" -> "supplier";
            case "purchaseprice", "cenazakupu", "cena", "cenanetto" -> "purchasePrice";
            case "deliveryno", "nrdostawy", "numerdostawy" -> "deliveryNo";
            case "externaldocumentno", "dokumentzewnetrzny", "wz", "nrwz" -> "externalDocumentNo";
            case "suppliertaxid", "nipdostawcy", "nip", "taxid" -> "supplierTaxId";
            case "supplieremail", "emaildostawcy", "email" -> "supplierEmail";
            case "supplierphone", "telefondostawcy", "telefon" -> "supplierPhone";
            case "productname", "produkt", "nazwaproduktu" -> "productName";
            case "notes", "uwagi", "opis" -> "notes";
            default -> null;
        };
    }

    private String normalizeHeader(String value) {
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return normalized.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");
    }

    private String generateDeliveryNo() {
        String generated;
        do {
            String datePart = timeService.nowDate().format(DELIVERY_NO_DATE_FORMAT);
            String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
            generated = "DEL-" + datePart + "-" + suffix;
        } while (deliveryRepository.existsByDeliveryNo(generated));
        return generated;
    }

    private String firstNonBlank(String first, String second) {
        return first != null && !first.isBlank() ? first : second;
    }

    private int excelRowNumber(int zeroBasedRowIndex) {
        return zeroBasedRowIndex + 1;
    }

    private record DeliveryExcelRow(
            String deliveryNo,
            String externalDocumentNo,
            String supplierName,
            String supplierTaxId,
            String supplierEmail,
            String supplierPhone,
            LocalDate receivedDate,
            String notes,
            Product product,
            String resolvedBarcode,
            String productName,
            String batchNo,
            Integer quantity,
            LocalDate expiryDate,
            BigDecimal purchasePrice
    ) {
        String deliveryNoKey() {
            return deliveryNo == null ? AUTO_DELIVERY_GROUP : deliveryNo;
        }
    }
}
