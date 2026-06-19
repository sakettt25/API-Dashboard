package com.apimonitor.controller;

import com.apimonitor.dto.NotificationResponse;
import com.apimonitor.security.JwtAuthenticationWebFilter;
import com.apimonitor.security.SecurityConfig;
import com.apimonitor.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockAuthentication;

@WebFluxTest(controllers = NotificationController.class)
@Import(SecurityConfig.class)
class NotificationControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockBean
    private NotificationService notificationService;

    @MockBean
    private JwtAuthenticationWebFilter jwtFilter;

    private Authentication mockAuth;

    @BeforeEach
    void setUp() {
        when(jwtFilter.filter(any(ServerWebExchange.class), any(WebFilterChain.class)))
                .thenAnswer(invocation -> {
                    WebFilterChain chain = invocation.getArgument(1);
                    ServerWebExchange exchange = invocation.getArgument(0);
                    return chain.filter(exchange);
                });

        mockAuth = new UsernamePasswordAuthenticationToken(
                "test@test.com",
                1L,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }

    @Test
    void getAllNotifications_Success() {
        NotificationResponse response = NotificationResponse.builder().id(10L).message("API UP").read(false).build();
        when(notificationService.getUserNotifications(1L)).thenReturn(Flux.just(response));

        webTestClient.mutateWith(mockAuthentication(mockAuth))
                .get()
                .uri("/api/notifications")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].message").isEqualTo("API UP");
    }

    @Test
    void getUnreadNotifications_Success() {
        NotificationResponse response = NotificationResponse.builder().id(10L).message("API DOWN").read(false).build();
        when(notificationService.getUnreadNotifications(1L)).thenReturn(Flux.just(response));

        webTestClient.mutateWith(mockAuthentication(mockAuth))
                .get()
                .uri("/api/notifications/unread")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].message").isEqualTo("API DOWN");
    }

    @Test
    void getUnreadCount_Success() {
        when(notificationService.getUnreadCount(1L)).thenReturn(Mono.just(5L));

        webTestClient.mutateWith(mockAuthentication(mockAuth))
                .get()
                .uri("/api/notifications/unread/count")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.count").isEqualTo(5);
    }

    @Test
    void markAsRead_Success() {
        NotificationResponse response = NotificationResponse.builder().id(10L).message("API UP").read(true).build();
        when(notificationService.markAsRead(10L, 1L)).thenReturn(Mono.just(response));

        webTestClient.mutateWith(mockAuthentication(mockAuth))
                .patch()
                .uri("/api/notifications/10/read")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.read").isEqualTo(true);
    }

    @Test
    void markAllAsRead_Success() {
        when(notificationService.markAllAsRead(1L)).thenReturn(Mono.just(3L));

        webTestClient.mutateWith(mockAuthentication(mockAuth))
                .patch()
                .uri("/api/notifications/read-all")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.updatedCount").isEqualTo(3);
    }
}
