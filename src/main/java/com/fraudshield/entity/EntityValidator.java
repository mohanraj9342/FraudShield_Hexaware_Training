package com.fraudshield.entity;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Package-private validation helpers shared across entity classes.
 */
final class EntityValidator {

    private EntityValidator() {
    }

    static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
        return value.trim();
    }

    static String requireEmail(String email) {
        String trimmed = requireNonBlank(email, "Email");
        if (!trimmed.contains("@") || !trimmed.contains(".")) {
            throw new IllegalArgumentException("Email format is invalid: " + email);
        }
        return trimmed;
    }

    static int requirePositiveId(int id, String fieldName) {
        if (id <= 0) {
            throw new IllegalArgumentException(fieldName + " must be positive.");
        }
        return id;
    }

    static long requirePositiveId(long id, String fieldName) {
        if (id <= 0) {
            throw new IllegalArgumentException(fieldName + " must be positive.");
        }
        return id;
    }

    static BigDecimal requirePositiveAmount(BigDecimal amount, String fieldName) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than 0.");
        }
        return amount;
    }

    static BigDecimal requireNonNegative(BigDecimal value, String fieldName) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(fieldName + " must be non-negative.");
        }
        return value;
    }

    static double requireRange(double value, double min, double max, String fieldName) {
        if (Double.isNaN(value) || value < min || value > max) {
            throw new IllegalArgumentException(fieldName + " must be between " + min + " and " + max + ".");
        }
        return value;
    }

    static String requireAllowed(String value, Set<String> allowed, String fieldName) {
        String trimmed = requireNonBlank(value, fieldName);
        if (!allowed.contains(trimmed)) {
            throw new IllegalArgumentException(fieldName + " must be one of " + allowed + ", got: " + trimmed);
        }
        return trimmed;
    }
}
