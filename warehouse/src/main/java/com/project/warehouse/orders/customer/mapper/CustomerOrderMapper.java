package com.project.warehouse.orders.customer.mapper;

import com.project.warehouse.orders.customer.dto.CustomerOrderItemResponse;
import com.project.warehouse.orders.customer.dto.CustomerOrderResponse;
import com.project.warehouse.orders.customer.dto.CustomerOrderStatusHistoryResponse;
import com.project.warehouse.orders.customer.domain.CustomerOrder;
import com.project.warehouse.orders.customer.domain.CustomerOrderItem;
import com.project.warehouse.orders.customer.domain.CustomerOrderStatusHistory;
import com.project.warehouse.catalog.product.domain.Product;

import java.util.List;

public final class CustomerOrderMapper {

    private CustomerOrderMapper() {
    }

    public static CustomerOrderResponse toResponse(CustomerOrder order, List<CustomerOrderStatusHistory> history) {
        return new CustomerOrderResponse(
                order.getId(),
                order.getOrderNo(),
                order.getCustomerName(),
                order.getStatus(),
                order.getItems().stream().map(CustomerOrderMapper::toItemResponse).toList(),
                history.stream().map(CustomerOrderMapper::toHistoryResponse).toList(),
                order.getCreatedAt(),
                order.getCreatedBy(),
                order.getUpdatedAt(),
                order.getUpdatedBy()
        );
    }

    private static CustomerOrderItemResponse toItemResponse(CustomerOrderItem item) {
        Product product = item.getProduct();
        return new CustomerOrderItemResponse(
                item.getId(),
                product == null ? null : product.getId(),
                product == null ? null : product.getName(),
                item.getRequestedQuantity(),
                item.getReservedQuantity(),
                item.getIssuedQuantity()
        );
    }

    private static CustomerOrderStatusHistoryResponse toHistoryResponse(CustomerOrderStatusHistory history) {
        return new CustomerOrderStatusHistoryResponse(
                history.getOldStatus(),
                history.getNewStatus(),
                history.getChangedAt(),
                history.getCreatedBy()
        );
    }
}
