package com.commerceflow.notification.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Immutable audit row for a single delivery attempt of a notification.
 */
@Entity
@Table(name = "delivery_logs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "notification_id", nullable = false)
    private Long notificationId;

    @Column(nullable = false)
    @Builder.Default
    private Integer attempt = 1;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(length = 50)
    private String provider;

    @Column(name = "provider_msg_id", length = 255)
    private String providerMsgId;

    @Column(columnDefinition = "TEXT")
    private String response;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public enum Status {
        SENT,
        DELIVERED,
        FAILED,
        SKIPPED
    }
}
