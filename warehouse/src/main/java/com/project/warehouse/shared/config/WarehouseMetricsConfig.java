package com.project.warehouse.shared.config;

import com.project.warehouse.orders.customer.domain.CustomerOrderStatus;
import com.project.warehouse.alert.infrastructure.AlertRepository;
import com.project.warehouse.orders.customer.infrastructure.CustomerOrderRepository;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import com.project.warehouse.admin.time.application.TimeService;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDate;
import java.util.List;

@Configuration
public class WarehouseMetricsConfig {

    public WarehouseMetricsConfig(MeterRegistry meterRegistry,
                                  AlertRepository alertRepository,
                                  StockEntryRepository stockEntryRepository,
                                  CustomerOrderRepository customerOrderRepository,
                                  TimeService timeService) {
        Gauge.builder("warehouse.alerts.active", alertRepository, AlertRepository::countByAcknowledgedFalse)
                .description("Number of active unacknowledged alerts")
                .register(meterRegistry);

        Gauge.builder("warehouse.stock.expiring_7_days", stockEntryRepository, repository -> {
                    LocalDate today = timeService.nowDate();
                    return repository.countExpiringBetween(today, today.plusDays(7));
                })
                .description("Number of positive stock entries expiring in 7 days")
                .register(meterRegistry);

        Gauge.builder("warehouse.orders.pending", customerOrderRepository, repository ->
                        repository.countByStatusIn(List.of(
                                CustomerOrderStatus.NEW,
                                CustomerOrderStatus.RESERVED,
                                CustomerOrderStatus.READY_FOR_PICKUP
                        )))
                .description("Number of pending customer orders")
                .register(meterRegistry);
    }
}
