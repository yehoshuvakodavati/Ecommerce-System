package com.commerceflow.notification.service;

import com.commerceflow.common.dto.PageResponse;
import com.commerceflow.common.exception.BusinessException;
import com.commerceflow.notification.dto.NotificationPreferenceResponse;
import com.commerceflow.notification.dto.NotificationResponse;
import com.commerceflow.notification.dto.UpdateNotificationPreferenceRequest;
import com.commerceflow.notification.email.EmailSender;
import com.commerceflow.notification.entity.DeliveryLog;
import com.commerceflow.notification.entity.Notification;
import com.commerceflow.notification.entity.NotificationPreference;
import com.commerceflow.notification.entity.NotificationTemplate;
import com.commerceflow.notification.entity.UserProfile;
import com.commerceflow.notification.repository.DeliveryLogRepository;
import com.commerceflow.notification.repository.NotificationPreferenceRepository;
import com.commerceflow.notification.repository.NotificationRepository;
import com.commerceflow.notification.repository.NotificationTemplateRepository;
import com.commerceflow.notification.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Creates and delivers notifications. Each saga event produces one notification
 * record (always persisted for the in-app feed) and one email attempt (if the
 * user's profile is cached and email is enabled for the category).
 *
 * <p>User emails are resolved from the local {@link UserProfile} CQRS read model
 * (populated from {@code user-created} events), so the service never makes a
 * synchronous call to auth-service.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationTemplateRepository templateRepository;
    private final NotificationPreferenceRepository preferenceRepository;
    private final UserProfileRepository userProfileRepository;
    private final DeliveryLogRepository deliveryLogRepository;
    private final EmailSender emailSender;

    // ===================== Event-driven creation =====================

    /**
     * Create and deliver a notification for a saga event.
     *
     * @param type         template/event name, e.g. ORDER_CONFIRMED
     * @param userId       the recipient
     * @param variables    placeholders to render into subject/body (firstName, orderNumber, ...)
     */
    @Transactional
    public void notify(String type, Long userId, Map<String, Object> variables) {
        // Enrich variables with the recipient's name from the local CQRS cache.
        UserProfile profile = userProfileRepository.findById(userId).orElse(null);
        if (profile != null && profile.getFirstName() != null) {
            variables.putIfAbsent("firstName", profile.getFirstName());
        }
        variables.putIfAbsent("firstName", "there");

        NotificationTemplate template = templateRepository
                .findByNameAndChannel(type, "EMAIL")
                .orElse(null);

        String subject = template != null ? render(template.getSubject(), variables) : type;
        String body = template != null ? render(template.getBody(), variables) : renderDefault(type, variables);

        // Always persist an in-app notification record.
        Notification notification = Notification.builder()
                .userId(userId)
                .type(type)
                .channel(Notification.Channel.EMAIL.name())
                .templateId(template != null ? template.getId() : null)
                .subject(subject)
                .body(body)
                .data(toJsonString(variables))
                .isRead(false)
                .build();
        notification = notificationRepository.save(notification);

        // Resolve the recipient email from the local CQRS cache.
        Optional<UserProfile> profileOpt = userProfileRepository.findById(userId);
        if (profileOpt.isEmpty()) {
            log.warn("No cached profile for userId={} — persisting notification only (no email)", userId);
            recordDelivery(notification, DeliveryLog.Status.SKIPPED, "no-profile", null);
            return;
        }

        // Respect the user's notification preferences.
        if (!emailOrderUpdatesEnabled(userId)) {
            log.info("User {} opted out of order-update emails — skipping send for {}", userId, type);
            recordDelivery(notification, DeliveryLog.Status.SKIPPED, "opted-out", null);
            return;
        }

        String to = profileOpt.get().getEmail();
        EmailSender.SendResult result = emailSender.send(to, subject, body);
        if (result.status() == EmailSender.SendStatus.SENT) {
            notification.setSentAt(LocalDateTime.now());
            notificationRepository.save(notification);
            recordDelivery(notification, DeliveryLog.Status.SENT, "smtp", result.detail());
        } else if (result.status() == EmailSender.SendStatus.SKIPPED) {
            recordDelivery(notification, DeliveryLog.Status.SKIPPED, "smtp", result.detail());
        } else {
            notification.setFailedAt(LocalDateTime.now());
            notification.setFailureReason(result.detail());
            notificationRepository.save(notification);
            recordDelivery(notification, DeliveryLog.Status.FAILED, "smtp", result.detail());
        }
    }

    private boolean emailOrderUpdatesEnabled(Long userId) {
        return preferenceRepository.findByUserId(userId)
                .map(NotificationPreference::getEmailOrderUpdates)
                .orElse(true); // default permissive
    }

    private void recordDelivery(Notification n, DeliveryLog.Status status, String provider, String response) {
        DeliveryLog log = DeliveryLog.builder()
                .notificationId(n.getId())
                .status(status.name())
                .provider(provider)
                .response(response)
                .build();
        deliveryLogRepository.save(log);
    }

    // ===================== Read API =====================

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> getUserNotifications(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Notification> notifications = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        return PageResponse.of(
                notifications.getContent().stream().map(this::mapToResponse).collect(Collectors.toList()),
                page, size, notifications.getTotalElements()
        );
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    @Transactional
    public void markRead(Long userId, Long notificationId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> BusinessException.notFound("Notification", notificationId));
        if (!n.getUserId().equals(userId)) {
            throw BusinessException.forbidden("Notification does not belong to you");
        }
        if (!n.getIsRead()) {
            n.setIsRead(true);
            n.setReadAt(LocalDateTime.now());
            notificationRepository.save(n);
        }
    }

    @Transactional
    public int markAllRead(Long userId) {
        return notificationRepository.markAllRead(userId, LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public NotificationPreferenceResponse getPreferences(Long userId) {
        NotificationPreference p = preferenceRepository.findByUserId(userId)
                .orElseGet(() -> defaultPreferences(userId));
        return mapToPreferenceResponse(p);
    }

    @Transactional
    public NotificationPreferenceResponse updatePreferences(Long userId, UpdateNotificationPreferenceRequest request) {
        NotificationPreference p = preferenceRepository.findByUserId(userId)
                .orElseGet(() -> defaultPreferences(userId));
        if (request.getEmailOrderUpdates() != null) p.setEmailOrderUpdates(request.getEmailOrderUpdates());
        if (request.getEmailPromotions() != null) p.setEmailPromotions(request.getEmailPromotions());
        if (request.getEmailSecurity() != null) p.setEmailSecurity(request.getEmailSecurity());
        if (request.getPushAll() != null) p.setPushAll(request.getPushAll());
        p = preferenceRepository.save(p);
        return mapToPreferenceResponse(p);
    }

    private NotificationPreference defaultPreferences(Long userId) {
        return NotificationPreference.builder().userId(userId).build();
    }

    // ===================== Helpers =====================

    private String render(String template, Map<String, Object> variables) {
        if (template == null) return "";
        String result = template;
        for (Map.Entry<String, Object> e : variables.entrySet()) {
            result = result.replace("{{" + e.getKey() + "}}", String.valueOf(e.getValue()));
        }
        return result;
    }

    private String renderDefault(String type, Map<String, Object> variables) {
        return type + ": " + toJsonString(variables);
    }

    private String toJsonString(Map<String, Object> variables) {
        if (variables == null || variables.isEmpty()) return null;
        // Minimal JSON serialization for the data column (no extra dependency needed).
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> e : variables.entrySet()) {
            if (!first) sb.append(",");
            sb.append("\"").append(e.getKey()).append("\":\"").append(e.getValue()).append("\"");
            first = false;
        }
        return sb.append("}").toString();
    }

    private NotificationResponse mapToResponse(Notification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .userId(n.getUserId())
                .type(n.getType())
                .channel(n.getChannel())
                .subject(n.getSubject())
                .body(n.getBody())
                .isRead(n.getIsRead())
                .createdAt(n.getCreatedAt())
                .sentAt(n.getSentAt())
                .build();
    }

    private NotificationPreferenceResponse mapToPreferenceResponse(NotificationPreference p) {
        return NotificationPreferenceResponse.builder()
                .userId(p.getUserId())
                .emailOrderUpdates(p.getEmailOrderUpdates())
                .emailPromotions(p.getEmailPromotions())
                .emailSecurity(p.getEmailSecurity())
                .pushAll(p.getPushAll())
                .build();
    }
}
