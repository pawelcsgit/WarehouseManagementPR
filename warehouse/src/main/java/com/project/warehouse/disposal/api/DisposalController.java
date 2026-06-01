package com.project.warehouse.disposal.api;

import com.project.warehouse.disposal.application.DisposalService;
import com.project.warehouse.disposal.domain.DisposalStatus;
import com.project.warehouse.disposal.dto.CreateDisposalRequest;
import com.project.warehouse.disposal.dto.DisposalDecisionRequest;
import com.project.warehouse.disposal.dto.DisposalResponse;
import com.project.warehouse.shared.security.SecurityExpressions;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/disposals")
@PreAuthorize(SecurityExpressions.SPECIALIST)
public class DisposalController {

    private final DisposalService disposalService;

    public DisposalController(DisposalService disposalService) {
        this.disposalService = disposalService;
    }

    @GetMapping
    public Page<DisposalResponse> getAll(
            @RequestParam(required = false) DisposalStatus status,
            @ParameterObject @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return disposalService.getAll(status, pageable);
    }

    @GetMapping("/{id}")
    public DisposalResponse getById(@PathVariable Long id) {
        return disposalService.getById(id);
    }

    @PostMapping
    public DisposalResponse create(@Valid @RequestBody CreateDisposalRequest request) {
        return disposalService.create(request);
    }

    @PostMapping("/{id}/execute")
    public DisposalResponse execute(@PathVariable Long id, @Valid @RequestBody(required = false) DisposalDecisionRequest request) {
        return disposalService.execute(id, request);
    }

    @PostMapping("/{id}/cancel")
    public DisposalResponse cancel(@PathVariable Long id, @Valid @RequestBody(required = false) DisposalDecisionRequest request) {
        return disposalService.cancel(id, request);
    }
}