package com.apimonitor.controller;

import com.apimonitor.dto.AuthResponse;
import com.apimonitor.dto.LoginRequest;
import com.apimonitor.dto.RegisterRequest;
import com.apimonitor.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

/**
 * REST controller for authentication endpoints.
 * Public endpoints — no JWT required.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * POST /api/auth/register — Register a new user account.
     */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    /**
     * POST /api/auth/login — Authenticate and receive a JWT token.
     */
    @PostMapping("/login")
    public Mono<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /**
     * POST /api/auth/verify — Verify OTP and receive a JWT token.
     */
    @PostMapping("/verify")
    public Mono<AuthResponse> verify(@Valid @RequestBody com.apimonitor.dto.VerifyOtpRequest request) {
        return authService.verifyOtp(request.getEmail(), request.getOtp());
    }
}
