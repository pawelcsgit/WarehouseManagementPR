package com.project.warehouse.security;

import tools.jackson.databind.ObjectMapper;
import com.project.warehouse.admin.time.api.AdminTimeController;
import com.project.warehouse.identity.api.AuthController;
import com.project.warehouse.catalog.category.api.CategoryController;
import com.project.warehouse.identity.dto.AuthRequest;
import com.project.warehouse.identity.dto.AuthResult;
import com.project.warehouse.catalog.category.dto.CategoryResponse;
import com.project.warehouse.identity.dto.CurrentUserResponse;
import com.project.warehouse.identity.dto.RegisterRequest;
import com.project.warehouse.admin.time.dto.TimeStatusResponse;
import com.project.warehouse.identity.application.AppUserDetailsService;
import com.project.warehouse.identity.application.AuthService;
import com.project.warehouse.catalog.category.application.CategoryService;
import com.project.warehouse.identity.application.JwtService;
import com.project.warehouse.admin.time.application.TimeService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        AuthController.class,
        CategoryController.class,
        AdminTimeController.class
})
@Import(SecurityAuthorizationWebTest.TestSecurityConfig.class)
class SecurityAuthorizationWebTest {

    @TestConfiguration
    @EnableWebSecurity
    static class TestSecurityConfig {

        @Bean
        SecurityFilterChain testFilterChain(HttpSecurity http) throws Exception {
            http.csrf(csrf -> csrf.disable())
                    .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                    .exceptionHandling(ex -> ex
                            .authenticationEntryPoint((request, response, authException) ->
                                    response.sendError(401, authException.getMessage()))
                            .accessDeniedHandler((request, response, accessDeniedException) ->
                                    response.sendError(403, accessDeniedException.getMessage()))
                    )
                    .authorizeHttpRequests(auth -> auth
                            .requestMatchers(HttpMethod.POST,
                                    "/api/auth/register",
                                    "/api/auth/login",
                                    "/api/auth/refresh",
                                    "/api/auth/logout"
                            ).permitAll()
                            .requestMatchers(HttpMethod.GET, "/api/auth/me").hasAnyRole("ADMIN", "WAREHOUSE_MANAGER", "WAREHOUSE_SPECIALIST", "WAREHOUSE_WORKER", "VIEWER")
                            .requestMatchers("/api/admin/**").hasRole("ADMIN")
                            .anyRequest().hasAnyRole("ADMIN", "WAREHOUSE_MANAGER", "WAREHOUSE_SPECIALIST", "WAREHOUSE_WORKER", "VIEWER")
                    );
            return http.build();
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private CategoryService categoryService;

    @MockitoBean
    private TimeService timeService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private AppUserDetailsService appUserDetailsService;

    @Test
    void login_shouldBePublicWithoutToken() throws Exception {
        AuthRequest request = new AuthRequest("pawel", "secret123");
        when(authService.login(request)).thenReturn(new AuthResult("jwt-token", "refresh-token", "pawel", Set.of("VIEWER")));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"))
                .andExpect(jsonPath("$.username").value("pawel"));
    }

    @Test
    void register_shouldBePublicWithoutToken() throws Exception {
        RegisterRequest request = new RegisterRequest("new-user", "secret123");
        when(authService.register(request)).thenReturn(new AuthResult("jwt-token-2", "refresh-token-2", "new-user", Set.of("VIEWER")));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token-2"))
                .andExpect(jsonPath("$.username").value("new-user"));
    }

    @Test
    void me_shouldReturn401WithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void me_shouldReturnCurrentUserForAuthenticatedUser() throws Exception {
        when(authService.me(any())).thenReturn(new CurrentUserResponse("pawel", Set.of("VIEWER")));

        mockMvc.perform(get("/api/auth/me")
                        .with(SecurityMockMvcRequestPostProcessors.user("pawel").roles("VIEWER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("pawel"))
                .andExpect(jsonPath("$.roles[0]").value("VIEWER"));
    }


    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "WAREHOUSE_MANAGER", "WAREHOUSE_SPECIALIST", "WAREHOUSE_WORKER", "VIEWER"})
    void me_shouldReturnAuthenticatedUserRoleForEachPredefinedRole(String role) throws Exception {
        when(authService.me(any())).thenReturn(new CurrentUserResponse("user-" + role.toLowerCase(), Set.of(role)));

        mockMvc.perform(get("/api/auth/me")
                        .with(SecurityMockMvcRequestPostProcessors.user("user-" + role.toLowerCase()).roles(role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("user-" + role.toLowerCase()))
                .andExpect(jsonPath("$.roles[0]").value(role));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "WAREHOUSE_MANAGER", "WAREHOUSE_SPECIALIST", "WAREHOUSE_WORKER", "VIEWER"})
    void categories_shouldAllowEveryPredefinedRole(String role) throws Exception {
        when(categoryService.getAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(
                new CategoryResponse(1L, "Nabial", "NAB", LocalDateTime.of(2026, 5, 12, 10, 0))
        ), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/api/categories")
                        .with(SecurityMockMvcRequestPostProcessors.user("user-" + role.toLowerCase()).roles(role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].code").value("NAB"));
    }

    @Test
    void categories_shouldReturn401WithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void categories_shouldReturn200ForAuthenticatedUserRole() throws Exception {
        when(categoryService.getAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(
                new CategoryResponse(1L, "Nabial", "NAB", LocalDateTime.of(2026, 5, 12, 10, 0))
        ), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/api/categories")
                        .with(SecurityMockMvcRequestPostProcessors.user("pawel").roles("VIEWER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].code").value("NAB"));
    }

    @Test
    void categories_shouldReturn403ForAuthenticatedRoleOutsidePolicy() throws Exception {
        mockMvc.perform(get("/api/categories")
                        .with(SecurityMockMvcRequestPostProcessors.user("pawel").roles("GUEST")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminTime_shouldReturn403ForNonAdminUser() throws Exception {
        mockMvc.perform(get("/api/admin/time")
                        .with(SecurityMockMvcRequestPostProcessors.user("pawel").roles("VIEWER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminTime_shouldReturn401WithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/admin/time"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminTime_shouldReturn200ForAdminUser() throws Exception {
        when(timeService.getStatus()).thenReturn(new TimeStatusResponse(
                LocalDateTime.of(2026, 5, 12, 12, 0),
                LocalDate.of(2026, 5, 12),
                false,
                "SYSTEM",
                "Europe/Warsaw"
        ));

        mockMvc.perform(get("/api/admin/time")
                        .with(SecurityMockMvcRequestPostProcessors.user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("SYSTEM"));
    }
}
