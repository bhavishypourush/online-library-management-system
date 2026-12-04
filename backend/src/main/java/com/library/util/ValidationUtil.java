package com.library.util;

import java.util.regex.Pattern;

/**
 * Backend input validation helpers.
 */
public final class ValidationUtil {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private ValidationUtil() {
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new AppException(400, fieldName + " is required");
        }
        return value.trim();
    }

    public static String requireValidEmail(String email) {
        String trimmed = requireNonBlank(email, "Email").toLowerCase();
        if (trimmed.length() > 150 || !EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new AppException(400, "Invalid email format");
        }
        return trimmed;
    }
}
