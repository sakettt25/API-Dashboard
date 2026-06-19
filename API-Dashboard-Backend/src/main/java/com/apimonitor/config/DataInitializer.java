package com.apimonitor.config;

import com.apimonitor.entity.User;
import com.apimonitor.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        String email = "saket@example.com";
        String rawPassword = "12345";
        
        userRepository.findByEmail(email)
                .switchIfEmpty(Mono.defer(() -> {
                    log.info("Creating default user: saket / 12345");
                    User defaultUser = User.builder()
                            .name("saket")
                            .email(email)
                            .password(passwordEncoder.encode(rawPassword))
                            .role("USER")
                            .createdAt(LocalDateTime.now())
                            .build();
                    return userRepository.save(defaultUser);
                }))
                .subscribe(user -> log.info("Default user {} is ready.", user.getEmail()));
    }
}
