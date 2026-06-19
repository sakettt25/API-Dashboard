package com.apimonitor.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDateTime;

/**
 * User entity mapped to the "users" table via R2DBC.
 * No JPA annotations — R2DBC uses @Table and @Id from spring-data-relational.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("users")
public class User {

    @Id
    private Long id;

    private String name;

    private String email;

    private String password;

    @Builder.Default
    private String role = "USER";

    @Column("is_verified")
    @Builder.Default
    private Boolean isVerified = false;

    private String otp;

    @Column("otp_expiry")
    private LocalDateTime otpExpiry;

    @Column("created_at")
    private LocalDateTime createdAt;
}
