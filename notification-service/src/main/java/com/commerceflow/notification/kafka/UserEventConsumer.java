package com.commerceflow.notification.kafka;

import com.commerceflow.common.event.BaseEvent;
import com.commerceflow.common.event.EventConstants;
import com.commerceflow.notification.entity.UserProfile;
import com.commerceflow.notification.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Maintains the notification service's local CQRS read model of users.
 * Consumes {@code user-created} events to cache the userId → email/name mapping
 * so the service can send emails without calling auth-service synchronously.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserEventConsumer {

    private final UserProfileRepository userProfileRepository;

    @KafkaListener(topics = EventConstants.TOPIC_USER_CREATED, groupId = "notification-service-group")
    public void onUserCreated(@Payload BaseEvent<?> event) {
        log.info("Received user-created event: {}", event.getEventId());
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = (Map<String, Object>) event.getPayload();
            Long userId = ((Number) payload.get("userId")).longValue();
            String email = (String) payload.get("email");
            String firstName = (String) payload.get("firstName");
            String lastName = (String) payload.get("lastName");
            String username = (String) payload.get("username");
            String phone = (String) payload.get("phone");
            @SuppressWarnings("unchecked")
            List<String> roles = (List<String>) payload.getOrDefault("roles", List.of());
            String role = roles.isEmpty() ? "CUSTOMER" : roles.get(0);

            UserProfile profile = userProfileRepository.findById(userId)
                    .orElseGet(() -> UserProfile.builder().userId(userId).build());
            profile.setEmail(email);
            profile.setFirstName(firstName);
            profile.setLastName(lastName);
            profile.setUsername(username);
            profile.setPhone(phone);
            profile.setRole(role);
            userProfileRepository.save(profile);
            log.info("Cached user profile for userId={}, email={}", userId, email);
        } catch (Exception e) {
            log.error("Error processing user-created event", e);
        }
    }
}
