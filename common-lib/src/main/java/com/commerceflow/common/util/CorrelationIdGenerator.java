package com.commerceflow.common.util;

import java.util.UUID;

/**
 * Generates correlation IDs for distributed tracing across services.
 */
public final class CorrelationIdGenerator {

    private static final String PREFIX = "cf-";

    private CorrelationIdGenerator() {}

    public static String generate() {
        return PREFIX + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }

    public static String generate(String context) {
        return PREFIX + context + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
