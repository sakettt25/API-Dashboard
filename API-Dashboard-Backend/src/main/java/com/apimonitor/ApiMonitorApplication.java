package com.apimonitor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Reactive API Monitoring Dashboard.
 * Uses Spring WebFlux (Netty) as the underlying server.
 */
@SpringBootApplication
public class ApiMonitorApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiMonitorApplication.class, args);
    }
}
