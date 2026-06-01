package com.project.warehouse.tasks.putaway.api;

import com.project.warehouse.tasks.putaway.dto.ConfirmPutawayTaskRequest;
import com.project.warehouse.tasks.putaway.dto.CreatePutawayTaskRequest;
import com.project.warehouse.tasks.putaway.dto.PutawayTaskResponse;
import com.project.warehouse.tasks.putaway.domain.PutawayTaskStatus;
import com.project.warehouse.tasks.putaway.application.PutawayTaskService;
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
@RequestMapping("/api/putaway-tasks")
public class PutawayTaskController {

    private final PutawayTaskService putawayTaskService;

    public PutawayTaskController(PutawayTaskService putawayTaskService) {
        this.putawayTaskService = putawayTaskService;
    }

    @PostMapping
    public PutawayTaskResponse create(@Valid @RequestBody CreatePutawayTaskRequest request) {
        return putawayTaskService.create(request);
    }

    @GetMapping
    public Page<PutawayTaskResponse> getTasks(
            @RequestParam(required = false) PutawayTaskStatus status,
            @ParameterObject @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return putawayTaskService.getTasks(status, pageable);
    }

    @GetMapping("/{id}")
    public PutawayTaskResponse getById(@PathVariable Long id) {
        return putawayTaskService.getById(id);
    }

    @PostMapping("/{id}/start")
    public PutawayTaskResponse start(@PathVariable Long id) {
        return putawayTaskService.start(id);
    }

    @PostMapping("/{id}/confirm")
    public PutawayTaskResponse confirm(@PathVariable Long id, @Valid @RequestBody(required = false) ConfirmPutawayTaskRequest request) {
        return putawayTaskService.confirm(id, request);
    }

    @PatchMapping("/{id}/cancel")
    public PutawayTaskResponse cancel(@PathVariable Long id) {
        return putawayTaskService.cancel(id);
    }
}