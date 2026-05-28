package com.project.warehouse.identity.application;

import com.project.warehouse.identity.dto.CreateRoleRequest;
import com.project.warehouse.identity.dto.RoleResponse;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.identity.domain.Role;
import com.project.warehouse.identity.infrastructure.RoleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class RoleService {

    private final RoleRepository roleRepository;

    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public List<RoleResponse> getAll() {
        return roleRepository.findAll().stream()
                .sorted(Comparator.comparing(Role::getName, String.CASE_INSENSITIVE_ORDER))
                .map(this::toResponse)
                .toList();
    }

    public Page<RoleResponse> getAll(Pageable pageable) {
        return roleRepository.findAll(pageable)
                .map(this::toResponse);
    }

    public RoleResponse getById(Long id) {
        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + id));
        return toResponse(role);
    }

    @Transactional
    public RoleResponse create(CreateRoleRequest request) {
        String normalizedName = normalizeRoleName(request.name());
        if (roleRepository.existsByName(normalizedName)) {
            throw new ConflictException("Role already exists: " + normalizedName);
        }

        Role saved = roleRepository.save(new Role(normalizedName));
        return toResponse(saved);
    }

    public static String normalizeRoleName(String rawName) {
        String trimmed = rawName == null ? "" : rawName.trim().toUpperCase();
        if (trimmed.startsWith("ROLE_")) {
            return trimmed.substring(5);
        }
        return trimmed;
    }

    private RoleResponse toResponse(Role role) {
        return new RoleResponse(role.getName());
    }
}
