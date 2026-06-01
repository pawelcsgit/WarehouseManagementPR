package com.project.warehouse.returns.api;

import com.project.warehouse.returns.dto.CreateCustomerReturnRequest;
import com.project.warehouse.returns.dto.CustomerReturnResponse;
import com.project.warehouse.returns.application.CustomerReturnService;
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
import org.springframework.web.bind.annotation.RestController;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@PreAuthorize(SecurityExpressions.MANAGER)
@RestController
@RequestMapping("/api/returns")
public class CustomerReturnController {
    private final CustomerReturnService returnService;

    public CustomerReturnController(CustomerReturnService returnService) {
        this.returnService = returnService;
    }

    @PostMapping
    public CustomerReturnResponse create(@Valid @RequestBody CreateCustomerReturnRequest request) {
        return returnService.create(request);
    }

    @GetMapping
    public Page<CustomerReturnResponse> getAll(
            @ParameterObject @PageableDefault(size = 10, sort = "returnedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return returnService.getAll(pageable);
    }

    @GetMapping("/{id}")
    public CustomerReturnResponse getById(@PathVariable Long id) {
        return returnService.getById(id);
    }
}