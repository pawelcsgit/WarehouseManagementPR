package com.project.warehouse.orders.customer.domain;

import com.project.warehouse.shared.audit.AuditableEntity;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "customer_orders",
        indexes = {
                @Index(name = "idx_customer_order_order_no", columnList = "order_no"),
                @Index(name = "idx_customer_order_status", columnList = "status")
        }
)
public class CustomerOrder extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_no", nullable = false, unique = true, length = 64)
    private String orderNo;

    @Column(name = "customer_name", nullable = false, length = 150)
    private String customerName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CustomerOrderStatus status = CustomerOrderStatus.NEW;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id asc")
    private List<CustomerOrderItem> items = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public String getOrderNo() {
        return orderNo;
    }

    public String getCustomerName() {
        return customerName;
    }

    public CustomerOrderStatus getStatus() {
        return status;
    }

    public List<CustomerOrderItem> getItems() {
        return items;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setOrderNo(String orderNo) {
        this.orderNo = orderNo;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public void setStatus(CustomerOrderStatus status) {
        this.status = status;
    }

    public void addItem(CustomerOrderItem item) {
        items.add(item);
        item.setOrder(this);
    }
}
