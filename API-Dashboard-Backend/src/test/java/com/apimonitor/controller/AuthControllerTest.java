package com.apimonitor.controller;

import com.apimonitor.dto.AuthResponse;
import com.apimonitor.dto.LoginRequest;
import com.apimonitor.dto.RegisterRequest;
import com.apimonitor.exception.UserAlreadyExistsException;
import com.apimonitor.security.JwtAuthenticationWebFilter;
import com.apimonitor.security.SecurityConfig;
import com.apimonitor.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@WebFluxTest(controllers = AuthController.class)
@Import(SecurityConfig.class) // Import security config to test public endpoints correctly
class AuthControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockBean
    private AuthService authService;

    // We must mock the JwtFilter because it's part of the SecurityConfig
    @MockBean
    private JwtAuthenticationWebFilter jwtFilter;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        // Ensure the mocked filter continues the chain instead of returning null
        when(jwtFilter.filter(any(ServerWebExchange.class), any(WebFilterChain.class)))
                .thenAnswer(invocation -> {
                    WebFilterChain chain = invocation.getArgument(1);
                    ServerWebExchange exchange = invocation.getArgument(0);
                    return chain.filter(exchange);
                });
    }

    @Test
    void register_Success() {
        RegisterRequest request = new RegisterRequest("Test User", "test@test.com", "password123");
        AuthResponse response = AuthResponse.builder().token("jwt-token").userId(1L).name("Test User").email("test@test.com").role("USER").build();

        when(authService.register(any(RegisterRequest.class))).thenReturn(Mono.just(response));

        webTestClient.post()
                .uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.token").isEqualTo("jwt-token")
                .jsonPath("$.userId").isEqualTo(1);
    }

    @Test
    void register_ValidationError() {
        // Missing name and invalid email
        RegisterRequest request = new RegisterRequest("", "invalid-email", "pass");

        webTestClient.post()
                .uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void login_Success() {
        LoginRequest request = new LoginRequest("test@test.com", "password123");
        AuthResponse response = AuthResponse.builder().token("jwt-token").userId(1L).email("test@test.com").build();

        when(authService.login(any(LoginRequest.class))).thenReturn(Mono.just(response));

        webTestClient.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.token").isEqualTo("jwt-token");
    }

    @Test
    void login_InvalidCredentials() {
        LoginRequest request = new LoginRequest("test@test.com", "wrongpassword");

        when(authService.login(any(LoginRequest.class))).thenReturn(Mono.error(new RuntimeException("Invalid email or password")));

        // Without GlobalExceptionHandler, Spring might return 500. We will rely on default behavior or the exception itself.
        webTestClient.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isUnauthorized();
    }
}
