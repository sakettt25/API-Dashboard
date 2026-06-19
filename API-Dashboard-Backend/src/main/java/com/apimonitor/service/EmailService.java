package com.apimonitor.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    public Mono<Void> sendOtpEmail(String toEmail, String otp) {
        return Mono.fromRunnable(() -> {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom("saketsauravcse@gmail.com");
                message.setTo(toEmail);
                message.setSubject("Your OTP for API Dashboard Registration");
                message.setText("Welcome to API Dashboard!\n\nYour verification code is: " + otp + "\n\nThis code is valid for 10 minutes.");
                
                mailSender.send(message);
                log.info("OTP email sent successfully to {}", toEmail);
            } catch (Exception e) {
                log.error("Failed to send OTP email to {}: {}", toEmail, e.getMessage());
                throw new RuntimeException("Failed to send email");
            }
        });
    }
}
