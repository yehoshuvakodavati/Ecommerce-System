package com.commerceflow.auth.kafka;

import com.commerceflow.common.event.BaseEvent;
import com.commerceflow.common.event.EventConstants;
import com.commerceflow.common.util.CorrelationIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishUserCreated(Long userId, String email, String firstName,
                                    String lastName, String username, String phone, String role) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("userId", userId);
        payload.put("email", email);
        payload.put("firstName", firstName);
        payload.put("lastName", lastName);
        payload.put("username", username);
        payload.put("phone", phone);
        payload.put("roles", List.of(role));

        BaseEvent<Map<String, Object>> event = BaseEvent.of(
                EventConstants.EVT_USER_CREATED,
                "auth-service",
                CorrelationIdGenerator.generate("signup"),
                payload
        );

        kafkaTemplate.send(EventConstants.TOPIC_USER_CREATED, String.valueOf(userId), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish user-created event for user {}", userId, ex);
                    } else {
                        log.info("Published user-created event for user {}", userId);
                    }
                });
    }

    public void publishUserVerified(Long userId, String email) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("userId", userId);
        payload.put("email", email);
        payload.put("verifiedAt", java.time.Instant.now().toString());

        BaseEvent<Map<String, Object>> event = BaseEvent.of(
                EventConstants.EVT_USER_VERIFIED,
                "auth-service",
                CorrelationIdGenerator.generate("verify"),
                payload
        );

        kafkaTemplate.send(EventConstants.TOPIC_USER_VERIFIED, String.valueOf(userId), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish user-verified event for user {}", userId, ex);
                    } else {
                        log.info("Published user-verified event for user {}", userId);
                    }
                });
    }
}
