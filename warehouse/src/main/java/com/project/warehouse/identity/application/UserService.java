package com.project.warehouse.identity.application;

import com.project.warehouse.identity.dto.CreateUserRequest;
import com.project.warehouse.identity.dto.UpdateUserRolesRequest;
import com.project.warehouse.identity.dto.UserResponse;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.identity.domain.Role;
import com.project.warehouse.identity.domain.User;
import com.project.warehouse.identity.infrastructure.RoleRepository;
import com.project.warehouse.identity.infrastructure.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UserResponse> getAll() {
        return userRepository.findAll().stream()
                .sorted(Comparator.comparing(User::getUsername, String.CASE_INSENSITIVE_ORDER))
                .map(this::toResponse)
                .toList();
    }

    public Page<UserResponse> getAll(Pageable pageable) {
        return userRepository.findAll(pageable)
                .map(this::toResponse);
    }

    public UserResponse getById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        return toResponse(user);
    }

    public User findEntityByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        User created = createUserEntity(
                request.username(),
                request.password(),
                request.enabled(),
                request.roles()
        );
        return toResponse(created);
    }

    @Transactional
    public UserResponse updateRoles(Long userId, UpdateUserRolesRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        user.setRoles(resolveRoles(request.roles()));
        return toResponse(user);
    }

    @Transactional
    public User createUserEntity(String username, String rawPassword, Boolean enabled, Set<String> rawRoles) {
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Username already exists: " + username);
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setEnabled(enabled == null || enabled);
        user.setRoles(resolveRoles(rawRoles));
        return userRepository.save(user);
    }

    private Set<Role> resolveRoles(Set<String> rawRoles) {
        if (rawRoles == null || rawRoles.isEmpty()) {
            throw new BadRequestException("At least one role is required");
        }

        Set<Role> roles = new LinkedHashSet<>();
        for (String rawRoleName : rawRoles) {
            String normalized = RoleService.normalizeRoleName(rawRoleName);
            Role role = roleRepository.findByName(normalized)
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + normalized));
            roles.add(role);
        }
        return roles;
    }

    private UserResponse toResponse(User user) {
        Set<String> roles = user.getRoles().stream()
                .map(Role::getName)
                .collect(LinkedHashSet::new, Set::add, Set::addAll);

        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEnabled(),
                roles,
                user.getCreatedAt()
        );
    }
}
