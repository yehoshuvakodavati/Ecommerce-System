package com.commerceflow.notification.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Per-user notification preferences. Controls which channels are active.
 * Defaults are permissive (email order updates on) so the saga emails land.
 */
@Entity
@Table(name = "notification_preferences")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "email_order_updates", nullable = false)
    @Builder.Default
    private Boolean emailOrderUpdates = true;

    @Column(name = "email_promotions", nullable = false)
    @Builder.Default
    private Boolean emailPromotions = true;

    @Column(name = "email_security", nullable = false)
    @Builder.Default
    private Boolean emailSecurity = true;

    @Column(name = "sms_order_updates", nullable = false)
    @Builder.Default
    private Boolean smsOrderUpdates = false;

    @Column(name = "sms_security", nullable = false)
    @Builder.Default
    private Boolean smsSecurity = true;

    @Column(name = "push_all", nullable = false)
    @Builder.Default
    private Boolean pushAll = true;

    @Column(name = "quiet_hours_start")
    private LocalTime quietHoursStart;

    @Column(name = "quiet_hours_end")
    private LocalTime quietHoursEnd;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
