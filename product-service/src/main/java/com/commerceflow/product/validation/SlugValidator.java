package com.commerceflow.product.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

/**
 * Validates {@link ValidSlug} fields.
 *
 * <p>A slug is one or more lowercase alphanumeric segments joined by single
 * hyphens — no leading/trailing/repeated hyphens, no uppercase, no underscores,
 * no spaces. {@code null} passes (presence is enforced by {@code @NotBlank}).
 */
public class SlugValidator implements ConstraintValidator<ValidSlug, String> {

    private static final Pattern SLUG_PATTERN =
            Pattern.compile("^[a-z0-9]+(?:-[a-z0-9]+)*$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return SLUG_PATTERN.matcher(value).matches();
    }
}
