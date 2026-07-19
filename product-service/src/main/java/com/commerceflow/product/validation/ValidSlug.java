package com.commerceflow.product.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Validates that a string is a well-formed URL slug: one or more lowercase
 * alphanumeric segments joined by single hyphens (e.g. {@code "wireless-mouse"}).
 *
 * <p>{@code null} values are considered valid so that the presence/blank check
 * stays the responsibility of {@code @NotBlank}; this annotation only governs
 * the format of a supplied value.
 *
 * <p>Implemented by {@link SlugValidator}.
 */
@Documented
@Constraint(validatedBy = SlugValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidSlug {

    String message() default "must be a valid slug (lowercase letters, digits, and single hyphens; e.g. 'wireless-mouse')";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
