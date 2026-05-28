package com.project.warehouse.returns.domain;

import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.shared.audit.AuditableEntity;
import com.project.warehouse.orders.customer.domain.CustomerOrder;
import com.project.warehouse.stock.domain.StockEntry;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "customer_returns", indexes = {
        @Index(name = "idx_customer_return_no", columnList = "return_no"),
        @Index(name = "idx_customer_return_order", columnList = "order_id")
})
public class CustomerReturn extends AuditableEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "return_no", nullable = false, unique = true, length = 80)
    private String returnNo;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "order_id")
    private CustomerOrder order;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "product_id", nullable = false)
    private Product product;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "stock_entry_id")
    private StockEntry stockEntry;
    @Column(nullable = false) private Integer quantity;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    private CustomerReturnQuality quality;
    @Column(length = 300) private String reason;
    @Column(name = "returned_at", nullable = false) private LocalDateTime returnedAt;
    public Long getId(){return id;} public String getReturnNo(){return returnNo;} public CustomerOrder getOrder(){return order;} public Product getProduct(){return product;} public StockEntry getStockEntry(){return stockEntry;} public Integer getQuantity(){return quantity;} public CustomerReturnQuality getQuality(){return quality;} public String getReason(){return reason;} public LocalDateTime getReturnedAt(){return returnedAt;}
    public void setId(Long id){this.id=id;} public void setReturnNo(String returnNo){this.returnNo=returnNo;} public void setOrder(CustomerOrder order){this.order=order;} public void setProduct(Product product){this.product=product;} public void setStockEntry(StockEntry stockEntry){this.stockEntry=stockEntry;} public void setQuantity(Integer quantity){this.quantity=quantity;} public void setQuality(CustomerReturnQuality quality){this.quality=quality;} public void setReason(String reason){this.reason=reason;} public void setReturnedAt(LocalDateTime returnedAt){this.returnedAt=returnedAt;}
}