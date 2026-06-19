package com.project.warehouse.identity.application;

import com.project.warehouse.identity.dto.AuthRequest;
import com.project.warehouse.identity.dto.AuthResult;
import com.project.warehouse.identity.dto.CurrentUserResponse;
import com.project.warehouse.identity.dto.RegisterRequest;
import com.project.warehouse.identity.domain.RefreshToken;
import com.project.warehouse.identity.domain.Role;
import com.project.warehouse.identity.domain.User;
import com.project.warehouse.identity.infrastructure.RoleRepository;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final AppUserDetailsService userDetailsService;
    private final JwtService jwtService;
    private final UserService userService;
    private final RoleRepository roleRepository;
    private final RefreshTokenService refreshTokenService;
    private final LoginRateLimiter loginRateLimiter;

    public AuthService(AuthenticationManager authenticationManager,
                       AppUserDetailsService userDetailsService,
                       JwtService jwtService,
                       UserService userService,
                       RoleRepository roleRepository,
                       RefreshTokenService refreshTokenService,
                       LoginRateLimiter loginRateLimiter) {
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
        this.userService = userService;
        this.roleRepository = roleRepository;
        this.refreshTokenService = refreshTokenService;
        this.loginRateLimiter = loginRateLimiter;
    }

    @Transactional
    public AuthResult register(RegisterRequest request) {
        ensureRoleExists("CLIENT");

        userService.createUserEntity(
                request.username(),
                request.password(),
                true,
                Set.of("CLIENT")
        );

        UserDetails userDetails = userDetailsService.loadUserByUsername(request.username());
        String token = jwtService.generateToken(userDetails);
        User user = userService.findEntityByUsername(request.username());
        String refreshToken = refreshTokenService.createForUser(user);

        Set<String> roles = userDetails.getAuthorities().stream()
                .map(a -> a.getAuthority().replaceFirst("^ROLE_", ""))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        return new AuthResult(token, refreshToken, request.username(), roles);
    }

    public AuthResult login(AuthRequest request) {
        loginRateLimiter.checkAllowed(request.username());

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password())
            );
        } catch (AuthenticationException ex) {
            loginRateLimiter.recordFailure(request.username());
            throw ex;
        }

        loginRateLimiter.recordSuccess(request.username());
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        String token = jwtService.generateToken(userDetails);
        User user = userService.findEntityByUsername(userDetails.getUsername());
        String refreshToken = refreshTokenService.createForUser(user);

        Set<String> roles = userDetails.getAuthorities().stream()
                .map(a -> a.getAuthority().replaceFirst("^ROLE_", ""))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        return new AuthResult(token, refreshToken, userDetails.getUsername(), roles);
    }

    @Transactional
    public AuthResult refresh(String refreshTokenValue) {
        RefreshToken refreshToken = refreshTokenService.validate(refreshTokenValue);
        User user = refreshToken.getUser();
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getUsername());
        String accessToken = jwtService.generateToken(userDetails);

        refreshTokenService.revoke(refreshTokenValue);
        String newRefreshToken = refreshTokenService.createForUser(user);

        Set<String> roles = userDetails.getAuthorities().stream()
                .map(a -> a.getAuthority().replaceFirst("^ROLE_", ""))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        return new AuthResult(accessToken, newRefreshToken, userDetails.getUsername(), roles);
    }

    @Transactional
    public void logout(String refreshTokenValue) {
        refreshTokenService.revoke(refreshTokenValue);
    }

    public CurrentUserResponse me(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new AuthenticationCredentialsNotFoundException("Authentication is required");
        }

        Set<String> roles = authentication.getAuthorities().stream()
                .map(a -> a.getAuthority().replaceFirst("^ROLE_", ""))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        return new CurrentUserResponse(authentication.getName(), roles);
    }

    private void ensureRoleExists(String roleName) {
        String normalized = RoleService.normalizeRoleName(roleName);
        if (!roleRepository.existsByName(normalized)) {
            roleRepository.save(new Role(normalized));
        }
    }
}
