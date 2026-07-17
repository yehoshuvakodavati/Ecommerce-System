package com.commerceflow.notification.email;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Sends plain-text emails via the configured SMTP server (MailHog in dev).
 * Email sending can be disabled with {@code app.notification.email-enabled=false},
 * in which case notifications are still persisted for the in-app feed.
 */
@Slf4j
@Component
public class EmailSender {

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final boolean emailEnabled;

    public EmailSender(JavaMailSender mailSender,
                       @Value("${app.notification.from-address:no-reply@commerceflow.local}") String fromAddress,
                       @Value("${app.notification.email-enabled:true}") boolean emailEnabled) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.emailEnabled = emailEnabled;
    }

    /**
     * Send an email. Returns the provider message id on success, or null if
     * disabled/failed (the caller records the outcome in a delivery log).
     */
    public SendResult send(String to, String subject, String body) {
        if (!emailEnabled) {
            log.info("Email disabled — skipping send to {}", to);
            return new SendResult(SendStatus.SKIPPED, null, "email-disabled");
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Email sent to {} subject='{}'", to, subject);
            return new SendResult(SendStatus.SENT, null, "ok");
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage());
            return new SendResult(SendStatus.FAILED, null, e.getMessage());
        }
    }

    public enum SendStatus { SENT, FAILED, SKIPPED }

    public record SendResult(SendStatus status, String providerMsgId, String detail) {}
}
