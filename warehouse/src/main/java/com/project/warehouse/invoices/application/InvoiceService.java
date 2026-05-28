package com.project.warehouse.invoices.application;

import com.project.warehouse.invoices.dto.CreatePaymentRequest;
import com.project.warehouse.invoices.dto.InvoiceImportResultResponse;
import com.project.warehouse.invoices.dto.InvoiceResponse;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.invoices.mapper.InvoiceMapper;
import com.project.warehouse.orders.customer.domain.CustomerOrder;
import com.project.warehouse.invoices.domain.Invoice;
import com.project.warehouse.invoices.domain.InvoiceItem;
import com.project.warehouse.invoices.domain.InvoiceStatus;
import com.project.warehouse.invoices.domain.Payment;
import com.project.warehouse.catalog.supplier.domain.Supplier;
import com.project.warehouse.orders.customer.infrastructure.CustomerOrderRepository;
import com.project.warehouse.invoices.infrastructure.InvoiceRepository;
import com.project.warehouse.invoices.infrastructure.PaymentRepository;
import com.project.warehouse.catalog.supplier.infrastructure.SupplierRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final CustomerOrderRepository orderRepository;
    private final SupplierRepository supplierRepository;
    private final PaymentRepository paymentRepository;

    public InvoiceService(InvoiceRepository invoiceRepository,
                          CustomerOrderRepository orderRepository,
                          SupplierRepository supplierRepository,
                          PaymentRepository paymentRepository) {
        this.invoiceRepository = invoiceRepository;
        this.orderRepository = orderRepository;
        this.supplierRepository = supplierRepository;
        this.paymentRepository = paymentRepository;
    }

    public Page<InvoiceResponse> getInvoices(Long supplierId, InvoiceStatus status, Pageable pageable) {
        return invoiceRepository.findByFilters(supplierId, status, pageable).map(InvoiceMapper::toResponse);
    }

    public InvoiceResponse getById(Long id) {
        Invoice invoice = getEntity(id);
        return InvoiceMapper.toResponse(invoice);
    }

    @Transactional
    public InvoiceImportResultResponse importInvoices(MultipartFile file) {
        List<String[]> rows = readCsv(file);
        Map<String, InvoiceDraft> drafts = new LinkedHashMap<>();
        int rowsRead = 0;

        for (int i = 0; i < rows.size(); i++) {
            String[] row = rows.get(i);
            if (isHeader(row, "invoiceNo")) {
                continue;
            }
            if (row.length < 12) {
                throw new BadRequestException("Invalid invoices CSV row " + (i + 1));
            }

            InvoiceRow invoiceRow = toInvoiceRow(row, i);
            drafts.computeIfAbsent(invoiceRow.invoiceNo(), key -> new InvoiceDraft(invoiceRow))
                    .addItem(invoiceRow);
            rowsRead++;
        }

        int imported = 0;
        int skipped = 0;
        for (InvoiceDraft draft : drafts.values()) {
            if (invoiceRepository.existsByInvoiceNo(draft.header.invoiceNo())) {
                skipped++;
                continue;
            }

            Invoice invoice = toInvoice(draft, file.getOriginalFilename());
            invoiceRepository.save(invoice);
            imported++;
        }

        return new InvoiceImportResultResponse(imported, skipped, rowsRead);
    }

    @Transactional
    public InvoiceResponse matchOrder(Long invoiceId, Long orderId) {
        Invoice invoice = getEntity(invoiceId);
        ensureNotRejected(invoice);
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        invoice.setOrder(order);
        invoice.setSourceOrderNo(order.getOrderNo());
        invoice.setStatus(InvoiceStatus.MATCHED);
        return InvoiceMapper.toResponse(invoice);
    }

    @Transactional
    public InvoiceResponse approve(Long invoiceId) {
        Invoice invoice = getEntity(invoiceId);
        ensureNotRejected(invoice);
        if (invoice.getStatus() == InvoiceStatus.PAID || invoice.getStatus() == InvoiceStatus.PARTIALLY_PAID) {
            throw new BadRequestException("Paid invoice cannot be approved again");
        }
        invoice.setStatus(InvoiceStatus.APPROVED);
        return InvoiceMapper.toResponse(invoice);
    }

    @Transactional
    public InvoiceResponse reject(Long invoiceId) {
        Invoice invoice = getEntity(invoiceId);
        if (!invoice.getPayments().isEmpty()) {
            throw new BadRequestException("Invoice with payments cannot be rejected");
        }
        invoice.setStatus(InvoiceStatus.REJECTED);
        return InvoiceMapper.toResponse(invoice);
    }

    @Transactional
    public InvoiceResponse addPayment(Long invoiceId, CreatePaymentRequest request) {
        Invoice invoice = getEntity(invoiceId);
        ensureNotRejected(invoice);
        if (invoice.getStatus() != InvoiceStatus.APPROVED
                && invoice.getStatus() != InvoiceStatus.PARTIALLY_PAID
                && invoice.getStatus() != InvoiceStatus.MATCHED) {
            throw new BadRequestException("Invoice must be matched or approved before payment");
        }

        Payment payment = new Payment();
        payment.setInvoice(invoice);
        payment.setPaymentDate(request.paymentDate());
        payment.setAmount(money(request.amount()));
        payment.setMethod(request.method());
        payment.setReference(request.reference());
        invoice.addPayment(payment);
        paymentRepository.save(payment);

        updatePaymentStatus(invoice);
        return InvoiceMapper.toResponse(invoice);
    }

    public byte[] generatePdf(Long invoiceId) {
        Invoice invoice = getEntity(invoiceId);
        List<String> lines = new ArrayList<>();
        lines.add("Invoice " + invoice.getInvoiceNo());
        lines.add("Status: " + invoice.getStatus());
        lines.add("Seller: " + invoice.getSellerName());
        lines.add("Buyer: " + invoice.getBuyerName());
        lines.add("Issue date: " + invoice.getIssueDate());
        lines.add("Due date: " + (invoice.getDueDate() == null ? "-" : invoice.getDueDate()));
        lines.add("Total net: " + invoice.getTotalNet());
        lines.add("Total VAT: " + invoice.getTotalVat());
        lines.add("Total gross: " + invoice.getTotalGross());
        lines.add("Items:");
        for (InvoiceItem item : invoice.getItems()) {
            lines.add(item.getProductName() + " | qty " + item.getQuantity() + " | gross " + item.getLineGross());
        }
        return simplePdf(lines);
    }

    private Invoice getEntity(Long id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found: " + id));
    }

    private void ensureNotRejected(Invoice invoice) {
        if (invoice.getStatus() == InvoiceStatus.REJECTED) {
            throw new BadRequestException("Rejected invoice cannot be modified");
        }
    }

    private void updatePaymentStatus(Invoice invoice) {
        BigDecimal paid = invoice.getPayments().stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (paid.compareTo(invoice.getTotalGross()) >= 0) {
            invoice.setStatus(InvoiceStatus.PAID);
        } else if (paid.signum() > 0) {
            invoice.setStatus(InvoiceStatus.PARTIALLY_PAID);
        }
    }

    private Invoice toInvoice(InvoiceDraft draft, String sourceFilename) {
        InvoiceRow header = draft.header;
        Invoice invoice = new Invoice();
        invoice.setInvoiceNo(header.invoiceNo());
        invoice.setIssueDate(header.issueDate());
        invoice.setDueDate(header.dueDate());
        invoice.setSellerName(header.sellerName());
        invoice.setSellerTaxId(header.sellerTaxId());
        invoice.setBuyerName(header.buyerName());
        invoice.setBuyerTaxId(header.buyerTaxId());
        invoice.setSourceFilename(sourceFilename);
        invoice.setSourceOrderNo(header.orderNo());
        invoice.setStatus(InvoiceStatus.IMPORTED);
        invoice.setSupplier(findOrCreateSupplier(header.sellerName(), header.sellerTaxId()));

        if (header.orderNo() != null) {
            orderRepository.findByOrderNo(header.orderNo()).ifPresent(order -> {
                invoice.setOrder(order);
                invoice.setStatus(InvoiceStatus.MATCHED);
            });
        }

        BigDecimal totalNet = BigDecimal.ZERO;
        BigDecimal totalVat = BigDecimal.ZERO;
        BigDecimal totalGross = BigDecimal.ZERO;

        for (InvoiceRow row : draft.items) {
            InvoiceItem item = new InvoiceItem();
            item.setProductName(row.productName());
            item.setQuantity(row.quantity());
            item.setUnitPriceNet(money(row.unitPriceNet()));
            item.setVatRate(row.vatRate());

            BigDecimal lineNet = money(row.unitPriceNet().multiply(BigDecimal.valueOf(row.quantity())));
            BigDecimal lineVat = money(lineNet.multiply(row.vatRate()).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
            BigDecimal lineGross = money(lineNet.add(lineVat));

            item.setLineNet(lineNet);
            item.setLineVat(lineVat);
            item.setLineGross(lineGross);
            invoice.addItem(item);

            totalNet = totalNet.add(lineNet);
            totalVat = totalVat.add(lineVat);
            totalGross = totalGross.add(lineGross);
        }

        invoice.setTotalNet(money(totalNet));
        invoice.setTotalVat(money(totalVat));
        invoice.setTotalGross(money(totalGross));
        return invoice;
    }

    private Supplier findOrCreateSupplier(String sellerName, String sellerTaxId) {
        if (sellerTaxId != null) {
            return supplierRepository.findByTaxId(sellerTaxId)
                    .or(() -> supplierRepository.findByNameIgnoreCase(sellerName))
                    .orElseGet(() -> createSupplier(sellerName, sellerTaxId));
        }
        return supplierRepository.findByNameIgnoreCase(sellerName)
                .orElseGet(() -> createSupplier(sellerName, null));
    }

    private Supplier createSupplier(String name, String taxId) {
        Supplier supplier = new Supplier();
        supplier.setName(name);
        supplier.setTaxId(taxId);
        supplier.setActive(true);
        return supplierRepository.save(supplier);
    }

    private InvoiceRow toInvoiceRow(String[] row, int rowIndex) {
        return new InvoiceRow(
                required(row[0], "invoiceNo", rowIndex),
                emptyToNull(row[1]),
                parseDate(row[2], "issueDate", rowIndex),
                parseOptionalDate(row[3], "dueDate", rowIndex),
                required(row[4], "sellerName", rowIndex),
                emptyToNull(row[5]),
                required(row[6], "buyerName", rowIndex),
                emptyToNull(row[7]),
                required(row[8], "productName", rowIndex),
                parsePositiveInt(row[9], "quantity", rowIndex),
                parseMoney(row[10], "unitPriceNet", rowIndex),
                parseVatRate(row[11], rowIndex)
        );
    }

    private List<String[]> readCsv(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Invoice CSV file is required");
        }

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
            throw new BadRequestException("Cannot read invoice CSV file");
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

    private boolean isHeader(String[] row, String firstColumnName) {
        return row.length > 0 && firstColumnName.equalsIgnoreCase(row[0].trim());
    }

    private String required(String value, String field, int rowIndex) {
        String normalized = emptyToNull(value);
        if (normalized == null) {
            throw new BadRequestException("Missing " + field + " in invoice CSV row " + (rowIndex + 1));
        }
        return normalized;
    }

    private String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private LocalDate parseDate(String value, String field, int rowIndex) {
        try {
            return LocalDate.parse(required(value, field, rowIndex));
        } catch (RuntimeException ex) {
            throw new BadRequestException("Invalid " + field + " in invoice CSV row " + (rowIndex + 1));
        }
    }

    private LocalDate parseOptionalDate(String value, String field, int rowIndex) {
        String normalized = emptyToNull(value);
        return normalized == null ? null : parseDate(normalized, field, rowIndex);
    }

    private int parsePositiveInt(String value, String field, int rowIndex) {
        try {
            int parsed = Integer.parseInt(required(value, field, rowIndex));
            if (parsed <= 0) {
                throw new NumberFormatException();
            }
            return parsed;
        } catch (NumberFormatException ex) {
            throw new BadRequestException("Invalid " + field + " in invoice CSV row " + (rowIndex + 1));
        }
    }

    private BigDecimal parseMoney(String value, String field, int rowIndex) {
        try {
            BigDecimal parsed = new BigDecimal(required(value, field, rowIndex).replace(',', '.'));
            if (parsed.signum() < 0) {
                throw new NumberFormatException();
            }
            return money(parsed);
        } catch (NumberFormatException ex) {
            throw new BadRequestException("Invalid " + field + " in invoice CSV row " + (rowIndex + 1));
        }
    }

    private BigDecimal parseVatRate(String value, int rowIndex) {
        BigDecimal rate = parseMoney(value, "vatRate", rowIndex);
        if (rate.compareTo(BigDecimal.ZERO) < 0 || rate.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BadRequestException("Invalid vatRate in invoice CSV row " + (rowIndex + 1));
        }
        return rate;
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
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

    private record InvoiceRow(
            String invoiceNo,
            String orderNo,
            LocalDate issueDate,
            LocalDate dueDate,
            String sellerName,
            String sellerTaxId,
            String buyerName,
            String buyerTaxId,
            String productName,
            int quantity,
            BigDecimal unitPriceNet,
            BigDecimal vatRate
    ) {}

    private static class InvoiceDraft {
        private final InvoiceRow header;
        private final List<InvoiceRow> items = new ArrayList<>();

        private InvoiceDraft(InvoiceRow header) {
            this.header = header;
        }

        private void addItem(InvoiceRow row) {
            items.add(row);
        }
    }
}