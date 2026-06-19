package com.apimonitor.controller;

import com.apimonitor.dto.ApiResponse;
import com.apimonitor.dto.ApiStatusResponse;
import com.apimonitor.dto.CreateApiRequest;
import com.apimonitor.dto.UpdateApiRequest;
import com.apimonitor.security.JwtAuthenticationWebFilter;
import com.apimonitor.security.SecurityConfig;
import com.apimonitor.service.MonitoredApiService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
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

@WebFluxTest(controllers = MonitoredApiController.class)
@Import(SecurityConfig.class)
class MonitoredApiControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockBean
    private MonitoredApiService apiService;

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

        // We set credentials to 1L, since extractUserId() casts auth.getCredentials() to Long
        mockAuth = new UsernamePasswordAuthenticationToken(
                "test@test.com",
                1L, // Important: This is the user ID extracted in the controller
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }

    @Test
    void createApi_Success() {
        CreateApiRequest request = new CreateApiRequest("GitHub", "https://api.github.com", "GET", 200, 5, 5);
        ApiResponse response = ApiResponse.builder().id(100L).name("GitHub").url("https://api.github.com").build();

        when(apiService.createApi(any(CreateApiRequest.class), eq(1L))).thenReturn(Mono.just(response));

        webTestClient.mutateWith(mockAuthentication(mockAuth))
                .post()
                .uri("/api/monitors")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo(100)
                .jsonPath("$.name").isEqualTo("GitHub");
    }

    @Test
    void getUserApis_Success() {
        ApiResponse response = ApiResponse.builder().id(100L).name("GitHub").build();

        when(apiService.getUserApis(1L)).thenReturn(Flux.just(response));

        webTestClient.mutateWith(mockAuthentication(mockAuth))
                .get()
                .uri("/api/monitors")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].id").isEqualTo(100);
    }

    @Test
    void getApiById_Success() {
        ApiResponse response = ApiResponse.builder().id(100L).name("GitHub").build();

        when(apiService.getApiById(100L, 1L)).thenReturn(Mono.just(response));

        webTestClient.mutateWith(mockAuthentication(mockAuth))
                .get()
                .uri("/api/monitors/100")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(100);
    }

    @Test
    void getApiStatus_Success() {
        ApiStatusResponse response = ApiStatusResponse.builder()
                .id(100L)
                .name("GitHub")
                .currentStatus("UP")
                .uptimePercentage(99.5)
                .build();

        when(apiService.getApiStatus(100L, 1L)).thenReturn(Mono.just(response));

        webTestClient.mutateWith(mockAuthentication(mockAuth))
                .get()
                .uri("/api/monitors/100/status")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.uptimePercentage").isEqualTo(99.5);
    }

    @Test
    void updateApi_Success() {
        UpdateApiRequest request = new UpdateApiRequest();
        request.setName("GitHub Updated");
        ApiResponse response = ApiResponse.builder().id(100L).name("GitHub Updated").build();

        when(apiService.updateApi(eq(100L), any(UpdateApiRequest.class), eq(1L))).thenReturn(Mono.just(response));

        webTestClient.mutateWith(mockAuthentication(mockAuth))
                .put()
                .uri("/api/monitors/100")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("GitHub Updated");
    }

    @Test
    void toggleActive_Success() {
        ApiResponse response = ApiResponse.builder().id(100L).active(false).build();

        when(apiService.toggleActive(100L, 1L)).thenReturn(Mono.just(response));

        webTestClient.mutateWith(mockAuthentication(mockAuth))
                .patch()
                .uri("/api/monitors/100/toggle")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.active").isEqualTo(false);
    }

    @Test
    void deleteApi_Success() {
        when(apiService.deleteApi(100L, 1L)).thenReturn(Mono.empty());

        webTestClient.mutateWith(mockAuthentication(mockAuth))
                .delete()
                .uri("/api/monitors/100")
                .exchange()
                .expectStatus().isNoContent();
    }
}
