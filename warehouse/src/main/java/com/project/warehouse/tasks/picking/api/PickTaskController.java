package com.project.warehouse.tasks.picking.api;

import com.project.warehouse.tasks.picking.dto.ConfirmPickTaskRequest;
import com.project.warehouse.tasks.picking.dto.PickTaskResponse;
import com.project.warehouse.tasks.picking.domain.PickTaskStatus;
import com.project.warehouse.tasks.picking.application.PickTaskService;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@PreAuthorize(SecurityExpressions.OPERATOR)
@RestController
@RequestMapping("/api/pick-tasks")
public class PickTaskController {

    private final PickTaskService pickTaskService;

    public PickTaskController(PickTaskService pickTaskService) {
        this.pickTaskService = pickTaskService;
    }

    @GetMapping
    public Page<PickTaskResponse> getTasks(
            @RequestParam(required = false) PickTaskStatus status,
            @RequestParam(required = false) Long orderId,
            @ParameterObject @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return pickTaskService.getTasks(status, orderId, pageable);
    }

    @GetMapping("/{id}")
    public PickTaskResponse getById(@PathVariable Long id) {
        return pickTaskService.getById(id);
    }

    @PostMapping("/{id}/start")
    public PickTaskResponse start(@PathVariable Long id) {
        return pickTaskService.start(id);
    }

    @PostMapping("/{id}/confirm")
    public PickTaskResponse confirm(@PathVariable Long id, @Valid @RequestBody(required = false) ConfirmPickTaskRequest request) {
        return pickTaskService.confirm(id, request);
    }
}