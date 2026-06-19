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
 * Entity representing a user notification.
 * Created when an API status transitions (UP→DOWN or DOWN→UP).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("notifications")
public class Notification {

    @Id
    private Long id;

    @Column("user_id")
    private Long userId;

    private String message;

    @Builder.Default
    private Boolean read = false;

    @Column("created_at")
    private LocalDateTime createdAt;
}
