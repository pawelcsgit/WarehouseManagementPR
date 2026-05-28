package com.project.warehouse.identity.application;

import com.project.warehouse.identity.domain.PredefinedRole;
import com.project.warehouse.identity.domain.Role;
import com.project.warehouse.identity.domain.User;
import com.project.warehouse.identity.infrastructure.RoleRepository;
import com.project.warehouse.identity.infrastructure.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class SecurityBootstrapService implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SecurityBootstrapService.class);

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${warehouse.security.seed-admin:false}")
    private boolean seedAdmin;

    @Value("${warehouse.security.admin.username:}")
    private String adminUsername;

    @Value("${warehouse.security.admin.password:}")
    private String adminPassword;

    public SecurityBootstrapService(RoleRepository roleRepository,
                                    UserRepository userRepository,
                                    PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        Map<String, Role> roles = ensurePredefinedRoles();
        Role adminRole = roles.get(PredefinedRole.ADMIN.name());

        if (!seedAdmin) {
            return;
        }

        if (adminUsername == null || adminUsername.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            log.warn("Skipping admin seeding: set warehouse.security.admin.username and warehouse.security.admin.password");
            return;
        }

        if (!userRepository.existsByUsername(adminUsername)) {
            User admin = new User();
            admin.setUsername(adminUsername.trim());
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setEnabled(true);
            admin.setRoles(Set.of(adminRole));
            userRepository.save(admin);
            log.info("Seeded admin user '{}'", adminUsername);
        }
    }

    private Map<String, Role> ensurePredefinedRoles() {
        return PredefinedRole.names().stream()
                .map(this::ensureRole)
                .collect(Collectors.toMap(Role::getName, Function.identity()));
    }

    private Role ensureRole(String roleName) {
        String normalized = RoleService.normalizeRoleName(roleName);
        return roleRepository.findByName(normalized)
                .orElseGet(() -> roleRepository.save(new Role(normalized)));
    }
}
