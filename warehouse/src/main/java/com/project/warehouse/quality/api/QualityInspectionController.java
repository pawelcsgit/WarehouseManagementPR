package com.project.warehouse.quality.api;

import com.project.warehouse.quality.dto.QualityInspectionDecisionRequest;
import com.project.warehouse.quality.dto.QualityInspectionResponse;
import com.project.warehouse.quality.domain.QualityInspectionStatus;
import com.project.warehouse.quality.application.QualityInspectionService;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@PreAuthorize(SecurityExpressions.MANAGER)
@RestController
@RequestMapping("/api/quality-inspections")
public class QualityInspectionController {

    private final QualityInspectionService qualityInspectionService;

    public QualityInspectionController(QualityInspectionService qualityInspectionService) {
        this.qualityInspectionService = qualityInspectionService;
    }

    @GetMapping
    public Page<QualityInspectionResponse> getAll(
            @RequestParam(required = false) QualityInspectionStatus status,
            @ParameterObject @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return qualityInspectionService.getAll(status, pageable);
    }

    @GetMapping("/{id}")
    public QualityInspectionResponse getById(@PathVariable Long id) {
        return qualityInspectionService.getById(id);
    }

    @PostMapping("/returns/{returnId}")
    public QualityInspectionResponse createForReturn(@PathVariable Long returnId) {
        return qualityInspectionService.createForReturn(returnId);
    }

    @PostMapping("/{id}/approve")
    public QualityInspectionResponse approve(@PathVariable Long id,
                                             @Valid @RequestBody(required = false) QualityInspectionDecisionRequest request) {
        return qualityInspectionService.approve(id, request);
    }

    @PostMapping("/{id}/reject")
    public QualityInspectionResponse reject(@PathVariable Long id,
                                            @Valid @RequestBody(required = false) QualityInspectionDecisionRequest request) {
        return qualityInspectionService.reject(id, request);
    }

    @PostMapping("/{id}/dispose")
    public QualityInspectionResponse dispose(@PathVariable Long id,
                                             @Valid @RequestBody(required = false) QualityInspectionDecisionRequest request) {
        return qualityInspectionService.dispose(id, request);
    }
}