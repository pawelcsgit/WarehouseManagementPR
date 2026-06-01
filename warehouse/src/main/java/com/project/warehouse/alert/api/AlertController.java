package com.project.warehouse.alert.api;

import com.project.warehouse.alert.dto.AcknowledgeAlertRequest;
import com.project.warehouse.alert.dto.AlertAcknowledgementHistoryResponse;
import com.project.warehouse.alert.dto.AlertResponse;
import com.project.warehouse.alert.domain.AlertType;
import com.project.warehouse.alert.application.AlertService;
import org.springdoc.core.annotations.ParameterObject;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.List;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@PreAuthorize(SecurityExpressions.SPECIALIST)
@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    public Page<AlertResponse> getActiveAlerts(
            @RequestParam(required = false) AlertType type,
            @ParameterObject
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return type == null
                ? alertService.getActiveAlerts(pageable)
                : alertService.getActiveAlertsByType(type, pageable);
    }

    @GetMapping("/stats/count-by-type")
    public Map<AlertType, Long> getAlertCountByType() {
        return alertService.getAlertCountByType();
    }

    @GetMapping("/{id}/acknowledgements")
    public List<AlertAcknowledgementHistoryResponse> getAcknowledgementHistory(@PathVariable Long id) {
        return alertService.getAcknowledgementHistory(id);
    }

    @PatchMapping("/{id}/acknowledge")
    public AlertResponse acknowledge(@PathVariable Long id, @Valid @RequestBody AcknowledgeAlertRequest request) {
        return alertService.acknowledgeAlert(id, request.acknowledgedBy());
    }
}
