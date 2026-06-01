package com.project.warehouse.admin.time.api;

import com.project.warehouse.admin.time.dto.TimeOverrideRequest;
import com.project.warehouse.admin.time.dto.TimeStatusResponse;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.admin.time.application.TimeService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@PreAuthorize(SecurityExpressions.ADMIN)
@RestController
@RequestMapping("/api/admin/time")
public class AdminTimeController {

    private final TimeService timeService;

    public AdminTimeController(TimeService timeService) {
        this.timeService = timeService;
    }

    @GetMapping
    public TimeStatusResponse getStatus() {
        return timeService.getStatus();
    }

    @PostMapping("/override")
    public TimeStatusResponse overrideTime(@RequestBody TimeOverrideRequest request) {
        boolean hasDate = request != null && request.date() != null;
        boolean hasDateTime = request != null && request.dateTime() != null;

        if (hasDate == hasDateTime) {
            throw new BadRequestException("Provide exactly one value: date or dateTime");
        }

        if (hasDate) {
            timeService.setOverride(request.date());
        } else {
            timeService.setOverride(request.dateTime());
        }

        return timeService.getStatus();
    }

    @DeleteMapping("/override")
    public TimeStatusResponse clearOverride() {
        timeService.clearOverride();
        return timeService.getStatus();
    }
}
