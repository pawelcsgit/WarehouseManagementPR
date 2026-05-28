package com.project.warehouse.invoices.domain;

import com.project.warehouse.shared.audit.AuditableEntity;
import com.project.warehouse.catalog.supplier.domain.Supplier;
import com.project.warehouse.orders.customer.domain.CustomerOrder;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "invoices",
        indexes = {
                @Index(name = "idx_invoice_invoice_no", columnList = "invoice_no"),
                @Index(name = "idx_invoice_order_id", columnList = "order_id"),
                @Index(name = "idx_invoice_supplier_id", columnList = "supplier_id"),
                @Index(name = "idx_invoice_status", columnList = "status"),
                @Index(name = "idx_invoice_issue_date", columnList = "issue_date")
        }
)
public class Invoice extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "invoice_no", nullable = false, unique = true, length = 80)
    private String invoiceNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private CustomerOrder order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private InvoiceStatus status = InvoiceStatus.IMPORTED;

    @Column(name = "source_order_no", length = 80)
    private String sourceOrderNo;

    @Column(name = "issue_date", nullable = false)
    private LocalDate issueDate;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "seller_name", nullable = false, length = 200)
    private String sellerName;

    @Column(name = "seller_tax_id", length = 32)
    private String sellerTaxId;

    @Column(name = "buyer_name", nullable = false, length = 200)
    private String buyerName;

    @Column(name = "buyer_tax_id", length = 32)
    private String buyerTaxId;

    @Column(name = "total_net", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalNet = BigDecimal.ZERO;

    @Column(name = "total_vat", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalVat = BigDecimal.ZERO;

    @Column(name = "total_gross", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalGross = BigDecimal.ZERO;

    @Column(name = "source_filename", length = 255)
    private String sourceFilename;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id asc")
    private List<InvoiceItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("paymentDate asc, id asc")
    private List<Payment> payments = new ArrayList<>();

    public Long getId() { return id; }
    public String getInvoiceNo() { return invoiceNo; }
    public CustomerOrder getOrder() { return order; }
    public Supplier getSupplier() { return supplier; }
    public InvoiceStatus getStatus() { return status == null ? InvoiceStatus.IMPORTED : status; }
    public String getSourceOrderNo() { return sourceOrderNo; }
    public LocalDate getIssueDate() { return issueDate; }
    public LocalDate getDueDate() { return dueDate; }
    public String getSellerName() { return sellerName; }
    public String getSellerTaxId() { return sellerTaxId; }
    public String getBuyerName() { return buyerName; }
    public String getBuyerTaxId() { return buyerTaxId; }
    public BigDecimal getTotalNet() { return totalNet; }
    public BigDecimal getTotalVat() { return totalVat; }
    public BigDecimal getTotalGross() { return totalGross; }
    public String getSourceFilename() { return sourceFilename; }
    public List<InvoiceItem> getItems() { return items; }
    public List<Payment> getPayments() { return payments; }

    public void setId(Long id) { this.id = id; }
    public void setInvoiceNo(String invoiceNo) { this.invoiceNo = invoiceNo; }
    public void setOrder(CustomerOrder order) { this.order = order; }
    public void setSupplier(Supplier supplier) { this.supplier = supplier; }
    public void setStatus(InvoiceStatus status) { this.status = status; }
    public void setSourceOrderNo(String sourceOrderNo) { this.sourceOrderNo = sourceOrderNo; }
    public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public void setSellerName(String sellerName) { this.sellerName = sellerName; }
    public void setSellerTaxId(String sellerTaxId) { this.sellerTaxId = sellerTaxId; }
    public void setBuyerName(String buyerName) { this.buyerName = buyerName; }
    public void setBuyerTaxId(String buyerTaxId) { this.buyerTaxId = buyerTaxId; }
    public void setTotalNet(BigDecimal totalNet) { this.totalNet = totalNet; }
    public void setTotalVat(BigDecimal totalVat) { this.totalVat = totalVat; }
    public void setTotalGross(BigDecimal totalGross) { this.totalGross = totalGross; }
    public void setSourceFilename(String sourceFilename) { this.sourceFilename = sourceFilename; }

    public void addItem(InvoiceItem item) {
        items.add(item);
        item.setInvoice(this);
    }

    public void addPayment(Payment payment) {
        payments.add(payment);
        payment.setInvoice(this);
    }
}