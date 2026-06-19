package com.project.warehouse.delivery.application;

import com.project.warehouse.delivery.domain.Delivery;
import com.project.warehouse.delivery.domain.DeliveryItem;
import com.project.warehouse.delivery.infrastructure.DeliveryRepository;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;

@Service
@Transactional(readOnly = true)
public class DeliveryInvoiceExcelService {

    private final DeliveryRepository deliveryRepository;

    public DeliveryInvoiceExcelService(DeliveryRepository deliveryRepository) {
        this.deliveryRepository = deliveryRepository;
    }

    public byte[] generateInvoiceExcel(Long deliveryId) {
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery not found: " + deliveryId));

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Invoice");
            CellStyle titleStyle = titleStyle(workbook);
            CellStyle headerStyle = headerStyle(workbook);
            CellStyle moneyStyle = moneyStyle(workbook);
            CellStyle borderedStyle = borderedStyle(workbook);

            int rowIndex = 0;
            Row titleRow = sheet.createRow(rowIndex++);
            createCell(titleRow, 0, "FAKTURA Z DOSTAWY", titleStyle);
            createCell(titleRow, 1, delivery.getDeliveryNo(), titleStyle);

            rowIndex++;
            rowIndex = createMetadata(sheet, rowIndex, delivery, borderedStyle);
            rowIndex++;

            Row header = sheet.createRow(rowIndex++);
            String[] headers = {"Produkt", "Kod kreskowy", "Partia", "Ilosc", "Data waznosci", "Cena netto", "Wartosc netto"};
            for (int i = 0; i < headers.length; i++) {
                createCell(header, i, headers[i], headerStyle);
            }

            BigDecimal totalNet = BigDecimal.ZERO;
            for (DeliveryItem item : delivery.getItems()) {
                Row row = sheet.createRow(rowIndex++);
                BigDecimal unitPrice = item.getPurchasePrice() == null ? BigDecimal.ZERO : item.getPurchasePrice();
                BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(item.getQuantity()));
                totalNet = totalNet.add(lineTotal);

                createCell(row, 0, item.getProductName(), borderedStyle);
                createCell(row, 1, item.getBarcode(), borderedStyle);
                createCell(row, 2, item.getBatchNo(), borderedStyle);
                createCell(row, 3, item.getQuantity(), borderedStyle);
                createCell(row, 4, item.getExpiryDate(), borderedStyle);
                createCell(row, 5, unitPrice, moneyStyle);
                createCell(row, 6, lineTotal, moneyStyle);
            }

            rowIndex++;
            Row totalRow = sheet.createRow(rowIndex);
            createCell(totalRow, 5, "Razem netto", headerStyle);
            createCell(totalRow, 6, totalNet, moneyStyle);

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(outputStream);
            return outputStream.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot generate delivery invoice Excel", ex);
        }
    }

    private int createMetadata(Sheet sheet, int rowIndex, Delivery delivery, CellStyle style) {
        Row documentRow = sheet.createRow(rowIndex++);
        createCell(documentRow, 0, "Dokument zewnetrzny", style);
        createCell(documentRow, 1, delivery.getExternalDocumentNo(), style);
        createCell(documentRow, 2, "Data dostawy", style);
        createCell(documentRow, 3, delivery.getReceivedDate(), style);

        Row supplierRow = sheet.createRow(rowIndex++);
        createCell(supplierRow, 0, "Dostawca", style);
        createCell(supplierRow, 1, delivery.getSupplierName(), style);
        createCell(supplierRow, 2, "NIP", style);
        createCell(supplierRow, 3, delivery.getSupplierTaxId(), style);

        Row contactRow = sheet.createRow(rowIndex++);
        createCell(contactRow, 0, "Email", style);
        createCell(contactRow, 1, delivery.getSupplierEmail(), style);
        createCell(contactRow, 2, "Telefon", style);
        createCell(contactRow, 3, delivery.getSupplierPhone(), style);

        return rowIndex;
    }

    private void createCell(Row row, int column, Object value, CellStyle style) {
        Cell cell = row.createCell(column);
        if (value instanceof BigDecimal decimal) {
            cell.setCellValue(decimal.doubleValue());
        } else if (value instanceof Number number) {
            cell.setCellValue(number.doubleValue());
        } else {
            cell.setCellValue(value == null ? "" : String.valueOf(value));
        }
        cell.setCellStyle(style);
    }

    private CellStyle titleStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 16);
        style.setFont(font);
        return style;
    }

    private CellStyle headerStyle(Workbook workbook) {
        CellStyle style = borderedStyle(workbook);
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private CellStyle moneyStyle(Workbook workbook) {
        CellStyle style = borderedStyle(workbook);
        style.setDataFormat(workbook.createDataFormat().getFormat("#,##0.00"));
        return style;
    }

    private CellStyle borderedStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        return style;
    }
}
