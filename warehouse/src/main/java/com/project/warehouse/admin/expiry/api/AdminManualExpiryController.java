package com.project.warehouse.admin.expiry.api;

import com.project.warehouse.alert.scheduler.ExpiryService;
import com.project.warehouse.admin.expiry.dto.ExpiryScanHistoryResponse;
import com.project.warehouse.admin.expiry.dto.ExpiryScanResponse;
import com.project.warehouse.admin.time.application.TimeService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.project.warehouse.shared.security.SecurityExpressions;

@PreAuthorize(SecurityExpressions.ADMIN)
@RestController
@RequestMapping("/api/admin/expiry")
public class AdminManualExpiryController {

    private final ExpiryService expiryService;
    private final TimeService timeService;

    @Value("${warehouse.expiry.warn-days:7}")
    private int defaultWarnDays;

    public AdminManualExpiryController(ExpiryService expiryService, TimeService timeService) {
        this.expiryService = expiryService;
        this.timeService = timeService;
    }

    @PostMapping("/scan-now")
    public ExpiryScanResponse scanNow(@RequestParam(required = false) Integer warnDays) {
        int effectiveWarnDays = warnDays == null ? defaultWarnDays : warnDays;
        effectiveWarnDays = Math.max(effectiveWarnDays, 0);

        int queuedAlerts = expiryService.generateManualExpiryAlerts(effectiveWarnDays);
        return new ExpiryScanResponse(queuedAlerts, effectiveWarnDays, timeService.nowDateTime());
    }

    @GetMapping("/history")
    public Page<ExpiryScanHistoryResponse> getScanHistory(
            @ParameterObject
            @PageableDefault(size = 10, sort = "scannedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return expiryService.getScanHistory(pageable);
    }
}
