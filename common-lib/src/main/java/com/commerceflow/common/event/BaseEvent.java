package com.commerceflow.common.event;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Base event envelope used by all Kafka messages in CommerceFlow.
 * Provides standard metadata for traceability, versioning, and routing.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BaseEvent<T> {

    private String eventId = UUID.randomUUID().toString();
    private String eventType;
    private String version = "1.0.0";
    private String source;
    private String correlationId;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", timezone = "UTC")
    private Instant timestamp = Instant.now();

    private T payload;

    public static <T> BaseEvent<T> of(String eventType, String source, String correlationId, T payload) {
        return BaseEvent.<T>builder()
                .eventType(eventType)
                .source(source)
                .correlationId(correlationId)
                .payload(payload)
                .build();
    }

    public static <T> BaseEvent<T> of(String eventType, String source, T payload) {
        return of(eventType, source, null, payload);
    }
}
