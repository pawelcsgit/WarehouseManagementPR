package com.project.warehouse.orders.customer.domain;

import com.project.warehouse.shared.audit.AuditableEntity;
import com.project.warehouse.stock.domain.StockEntry;
import jakarta.persistence.*;

@Entity
@Table(
        name = "customer_order_reservations",
        indexes = {
                @Index(name = "idx_order_reservation_order", columnList = "order_id"),
                @Index(name = "idx_order_reservation_item", columnList = "order_item_id"),
                @Index(name = "idx_order_reservation_entry", columnList = "stock_entry_id")
        }
)
public class CustomerOrderReservation extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_item_id", nullable = false)
    private CustomerOrderItem orderItem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stock_entry_id", nullable = false)
    private StockEntry stockEntry;

    @Column(nullable = false)
    private Integer quantity;

    public Long getId() {
        return id;
    }

    public CustomerOrder getOrder() {
        return order;
    }

    public CustomerOrderItem getOrderItem() {
        return orderItem;
    }

    public StockEntry getStockEntry() {
        return stockEntry;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setOrder(CustomerOrder order) {
        this.order = order;
    }

    public void setOrderItem(CustomerOrderItem orderItem) {
        this.orderItem = orderItem;
    }

    public void setStockEntry(StockEntry stockEntry) {
        this.stockEntry = stockEntry;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}
