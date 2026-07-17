package com.commerceflow.notification.config;

import com.commerceflow.notification.entity.NotificationTemplate;
import com.commerceflow.notification.repository.NotificationTemplateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Seeds the default notification templates on startup if they don't exist.
 * Template bodies use {{variable}} placeholders replaced at render time.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TemplateSeeder {

    private final NotificationTemplateRepository templateRepository;

    @EventListener(ApplicationReadyEvent.class)
    public void seedTemplates() {
        seed("ORDER_CONFIRMED", "EMAIL", "Your CommerceFlow order {{orderNumber}} is confirmed",
                "Hi {{firstName}},\n\nGreat news! Your order {{orderNumber}} has been confirmed and is now being processed.\n\nOrder total: {{currency}} {{amount}}\n\nWe'll let you know once it ships.\n\nThanks for shopping with CommerceFlow!");
        seed("ORDER_CANCELLED", "EMAIL", "Your CommerceFlow order {{orderNumber}} was cancelled",
                "Hi {{firstName}},\n\nYour order {{orderNumber}} has been cancelled.\n\nReason: {{reason}}\n\nAny reserved stock has been released. If you believe this was a mistake, please contact support.\n\nCommerceFlow");
        seed("PAYMENT_SUCCESS", "EMAIL", "Payment received for order {{orderNumber}}",
                "Hi {{firstName}},\n\nWe received your payment of {{currency}} {{amount}} for order {{orderNumber}}.\n\nYour order is now being prepared for shipment.\n\nCommerceFlow");
        seed("PAYMENT_FAILED", "EMAIL", "Payment failed for order {{orderNumber}}",
                "Hi {{firstName}},\n\nWe couldn't process your payment of {{currency}} {{amount}} for order {{orderNumber}}.\n\nReason: {{reason}}\n\nYour order has been cancelled and any reserved stock released. Please try again or use a different payment method.\n\nCommerceFlow");
        seed("WELCOME", "EMAIL", "Welcome to CommerceFlow, {{firstName}}!",
                "Hi {{firstName}},\n\nWelcome to CommerceFlow! Your account is ready.\n\nStart browsing at http://localhost:5173\n\nCommerceFlow");
        log.info("Default notification templates ensured");
    }

    private void seed(String name, String channel, String subject, String body) {
        if (templateRepository.findByNameAndChannel(name, channel).isEmpty()) {
            NotificationTemplate t = NotificationTemplate.builder()
                    .name(name)
                    .channel(channel)
                    .subject(subject)
                    .body(body)
                    .isActive(true)
                    .build();
            templateRepository.save(t);
        }
    }
}
