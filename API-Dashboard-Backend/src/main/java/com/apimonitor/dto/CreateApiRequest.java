package com.apimonitor.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for creating a new monitored API.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateApiRequest {

    @NotBlank(message = "API name is required")
    @Size(max = 100, message = "Name must not exceed 100 characters")
    private String name;

    @NotBlank(message = "URL is required")
    @Size(max = 500, message = "URL must not exceed 500 characters")
    private String url;

    @Pattern(regexp = "^(GET|POST|PUT|DELETE|PATCH|HEAD|OPTIONS)$",
             message = "Method must be a valid HTTP method")
    private String method = "GET";

    @Min(value = 100, message = "Expected status must be at least 100")
    @Max(value = 599, message = "Expected status must be at most 599")
    private Integer expectedStatus = 200;

    @Min(value = 1, message = "Timeout must be at least 1 second")
    @Max(value = 60, message = "Timeout must not exceed 60 seconds")
    private Integer timeoutSeconds = 5;

    @Min(value = 1, message = "Interval must be at least 1 minute")
    @Max(value = 1440, message = "Interval must not exceed 1440 minutes (24 hours)")
    private Integer intervalMinutes = 5;
}
