package com.apimonitor.controller;

import com.apimonitor.entity.ApiCheckHistory;
import com.apimonitor.entity.MonitoredApi;
import com.apimonitor.exception.GlobalExceptionHandler;
import com.apimonitor.repository.ApiCheckHistoryRepository;
import com.apimonitor.repository.MonitoredApiRepository;
import com.apimonitor.security.JwtAuthenticationWebFilter;
import com.apimonitor.security.SecurityConfig;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockAuthentication;

@WebFluxTest(controllers = HistoryController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class HistoryControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockBean
    private ApiCheckHistoryRepository historyRepository;

    @MockBean
    private MonitoredApiRepository apiRepository;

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
    void getHistory_Success() {
        MonitoredApi api = MonitoredApi.builder().id(100L).userId(1L).build();
        ApiCheckHistory check = ApiCheckHistory.builder()
                .id(10L).apiId(100L).statusCode(200).success(true).checkedAt(LocalDateTime.now())
                .build();

        when(apiRepository.findByIdAndUserId(100L, 1L)).thenReturn(Mono.just(api));
        when(historyRepository.findByApiIdOrderByCheckedAtDesc(100L)).thenReturn(Flux.just(check));

        webTestClient.mutateWith(mockAuthentication(mockAuth))
                .get()
                .uri("/api/history/100")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].statusCode").isEqualTo(200);
    }

    @Test
    void getHistory_ApiNotFound() {
        when(apiRepository.findByIdAndUserId(100L, 1L)).thenReturn(Mono.empty());

        webTestClient.mutateWith(mockAuthentication(mockAuth))
                .get()
                .uri("/api/history/100")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.message").isEqualTo("API not found with id: 100");
    }

    @Test
    void getRecentHistory_Success() {
        MonitoredApi api = MonitoredApi.builder().id(100L).userId(1L).build();
        ApiCheckHistory check = ApiCheckHistory.builder()
                .id(10L).apiId(100L).statusCode(500).success(false).checkedAt(LocalDateTime.now())
                .build();

        when(apiRepository.findByIdAndUserId(100L, 1L)).thenReturn(Mono.just(api));
        when(historyRepository.findRecentByApiId(100L, 20)).thenReturn(Flux.just(check));

        webTestClient.mutateWith(mockAuthentication(mockAuth))
                .get()
                .uri("/api/history/100/recent")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].statusCode").isEqualTo(500)
                .jsonPath("$[0].success").isEqualTo(false);
    }
}
