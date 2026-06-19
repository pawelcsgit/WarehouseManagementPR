package com.project.warehouse.stock.application;

import com.project.warehouse.shared.exception.BadRequestException;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
public class StockReceiveTemplateService {

    private static final String[] HEADERS = {
            "barcode",
            "batchNo",
            "quantity",
            "expiryDate",
            "receivedDate",
            "supplier",
            "purchasePrice",
            "deliveryNo",
            "externalDocumentNo",
            "supplierTaxId",
            "supplierEmail",
            "supplierPhone",
            "productName",
            "notes"
    };

    public byte[] generateTemplate() {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            createDeliveriesSheet(workbook);
            createReadmeSheet(workbook);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new BadRequestException("Cannot generate delivery Excel template");
        }
    }

    private void createDeliveriesSheet(Workbook workbook) {
        Sheet sheet = workbook.createSheet("Deliveries");
        CellStyle headerStyle = headerStyle(workbook);
        Row header = sheet.createRow(0);
        for (int i = 0; i < HEADERS.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(HEADERS[i]);
            cell.setCellStyle(headerStyle);
        }

        Row sample1 = sheet.createRow(1);
        sample1.createCell(0).setCellValue("5900000000001");
        sample1.createCell(1).setCellValue("B-MLE-EXCEL-001");
        sample1.createCell(2).setCellValue(24);
        sample1.createCell(3).setCellValue("2026-07-15");
        sample1.createCell(4).setCellValue("2026-06-07");
        sample1.createCell(5).setCellValue("Mlekovita");
        sample1.createCell(6).setCellValue(4.00);
        sample1.createCell(7).setCellValue("DEL-20260607-001");
        sample1.createCell(8).setCellValue("WZ/2026/001");
        sample1.createCell(9).setCellValue("1234567890");
        sample1.createCell(10).setCellValue("kontakt@mlekovita.pl");
        sample1.createCell(11).setCellValue("500600700");
        sample1.createCell(12).setCellValue("Mleko 2% 1L");
        sample1.createCell(13).setCellValue("Przykladowa dostawa nabialu");

        Row sample2 = sheet.createRow(2);
        sample2.createCell(0).setCellValue("");
        sample2.createCell(1).setCellValue("B-KUR-EXCEL-001");
        sample2.createCell(2).setCellValue(15);
        sample2.createCell(3).setCellValue("2026-06-20");
        sample2.createCell(4).setCellValue("2026-06-07");
        sample2.createCell(5).setCellValue("Drobiarz");
        sample2.createCell(6).setCellValue(14.00);
        sample2.createCell(7).setCellValue("DEL-20260607-002");
        sample2.createCell(8).setCellValue("WZ/2026/002");
        sample2.createCell(9).setCellValue("9876543210");
        sample2.createCell(10).setCellValue("biuro@drobiarz.pl");
        sample2.createCell(11).setCellValue("501600700");
        sample2.createCell(12).setCellValue("Kurczak filet");
        sample2.createCell(13).setCellValue("Przyklad identyfikacji po nazwie produktu");

        for (int i = 0; i < HEADERS.length; i++) {
            sheet.autoSizeColumn(i);
        }
        sheet.createFreezePane(0, 1);
    }

    private void createReadmeSheet(Workbook workbook) {
        Sheet sheet = workbook.createSheet("README");
        CellStyle headerStyle = headerStyle(workbook);
        String[] readmeHeaders = {"Kolumna", "Wymagana", "Format", "Przyklad"};
        Row header = sheet.createRow(0);
        for (int i = 0; i < readmeHeaders.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(readmeHeaders[i]);
            cell.setCellStyle(headerStyle);
        }

        addReadmeRow(sheet, 1, "barcode", "TAK, jesli brak productName", "13 cyfr EAN-13", "5900000000001");
        addReadmeRow(sheet, 2, "productName", "TAK, jesli brak barcode", "nazwa produktu z bazy", "Mleko 2% 1L");
        addReadmeRow(sheet, 3, "batchNo", "TAK", "tekst, unikalny dla produktu", "B-MLE-EXCEL-001");
        addReadmeRow(sheet, 4, "quantity", "TAK", "liczba calkowita > 0", "24");
        addReadmeRow(sheet, 5, "expiryDate", "TAK", "yyyy-MM-dd", "2026-07-15");
        addReadmeRow(sheet, 6, "receivedDate", "NIE", "yyyy-MM-dd", "2026-06-07");
        addReadmeRow(sheet, 7, "supplier", "TAK", "tekst", "Mlekovita");
        addReadmeRow(sheet, 8, "purchasePrice", "TAK", "kwota", "4.00");
        addReadmeRow(sheet, 9, "deliveryNo", "NIE", "tekst, unikalny numer dostawy", "DEL-20260607-001");
        addReadmeRow(sheet, 10, "externalDocumentNo", "NIE", "tekst", "WZ/2026/001");
        addReadmeRow(sheet, 11, "supplierTaxId", "NIE", "NIP / tax id", "1234567890");
        addReadmeRow(sheet, 12, "supplierEmail", "NIE", "email", "kontakt@mlekovita.pl");
        addReadmeRow(sheet, 13, "supplierPhone", "NIE", "telefon", "500600700");
        addReadmeRow(sheet, 14, "notes", "NIE", "tekst", "Przykladowa dostawa");

        for (int i = 0; i < readmeHeaders.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private void addReadmeRow(Sheet sheet, int rowIndex, String column, String required, String format, String example) {
        Row row = sheet.createRow(rowIndex);
        row.createCell(0).setCellValue(column);
        row.createCell(1).setCellValue(required);
        row.createCell(2).setCellValue(format);
        row.createCell(3).setCellValue(example);
    }

    private CellStyle headerStyle(Workbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);

        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }
}
