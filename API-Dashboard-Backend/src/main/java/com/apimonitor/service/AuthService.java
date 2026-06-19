package com.apimonitor.service;

import com.apimonitor.dto.AuthResponse;
import com.apimonitor.dto.LoginRequest;
import com.apimonitor.dto.RegisterRequest;
import com.apimonitor.entity.User;
import com.apimonitor.exception.UserAlreadyExistsException;
import com.apimonitor.repository.UserRepository;
import com.apimonitor.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.Random;

/**
 * Service handling user registration and authentication.
 * All operations are fully reactive — no .block() calls.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final EmailService emailService;

    /**
     * Register a new user.
     * Checks for duplicate email, hashes password, saves user, returns JWT.
     */
    public Mono<AuthResponse> register(RegisterRequest request) {
        return userRepository.existsByEmail(request.getEmail())
                .flatMap(exists -> {
                    if (exists) {
                        return Mono.error(new UserAlreadyExistsException(
                                "User with email " + request.getEmail() + " already exists"));
                    }

                    String otp = String.format("%06d", new Random().nextInt(999999));

                    User user = User.builder()
                            .name(request.getName())
                            .email(request.getEmail())
                            .password(passwordEncoder.encode(request.getPassword()))
                            .role("USER")
                            .isVerified(false)
                            .otp(otp)
                            .otpExpiry(LocalDateTime.now().plusMinutes(10))
                            .createdAt(LocalDateTime.now())
                            .build();

                    return userRepository.save(user)
                            .flatMap(savedUser -> emailService.sendOtpEmail(savedUser.getEmail(), otp)
                                    .thenReturn(savedUser));
                })
                .map(user -> AuthResponse.builder()
                        .token(null) // Token is null until OTP is verified
                        .userId(user.getId())
                        .name(user.getName())
                        .email(user.getEmail())
                        .role(user.getRole())
                        .build());
    }

    /**
     * Authenticate user with email and password.
     * Returns JWT on success, error on invalid credentials.
     */
    public Mono<AuthResponse> login(LoginRequest request) {
        return userRepository.findByEmail(request.getEmail())
                .filter(user -> passwordEncoder.matches(request.getPassword(), user.getPassword()))
                .flatMap(user -> {
                    if (!Boolean.TRUE.equals(user.getIsVerified())) {
                        return Mono.error(new RuntimeException("Account not verified. Please verify your OTP."));
                    }
                    return Mono.just(this.buildAuthResponse(user));
                })
                .switchIfEmpty(Mono.error(
                        new RuntimeException("Invalid email or password")));
    }

    /**
     * Build AuthResponse with a fresh JWT token.
     */
    private AuthResponse buildAuthResponse(User user) {
        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole());

        return AuthResponse.builder()
                .token(token)
                .userId(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .build();
    }

    /**
     * Verify OTP and activate user account.
     */
    public Mono<AuthResponse> verifyOtp(String email, String otp) {
        return userRepository.findByEmail(email)
                .flatMap(user -> {
                    if (Boolean.TRUE.equals(user.getIsVerified())) {
                        return Mono.error(new RuntimeException("User already verified"));
                    }
                    if (!otp.equals(user.getOtp())) {
                        return Mono.error(new RuntimeException("Invalid OTP"));
                    }
                    if (user.getOtpExpiry().isBefore(LocalDateTime.now())) {
                        return Mono.error(new RuntimeException("OTP has expired"));
                    }

                    user.setIsVerified(true);
                    user.setOtp(null);
                    user.setOtpExpiry(null);

                    return userRepository.save(user);
                })
                .map(this::buildAuthResponse)
                .switchIfEmpty(Mono.error(new RuntimeException("User not found")));
    }
}
