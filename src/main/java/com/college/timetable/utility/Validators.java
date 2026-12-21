package com.college.timetable.utility;

import com.college.timetable.exception.ValidationException;

import java.util.regex.Pattern;

/** Small input-validation helpers that throw {@link ValidationException} with a user-friendly message. */
public final class Validators {
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private Validators() { }

    public static String required(String value, String field) {
        if (value == null || value.isBlank()) throw new ValidationException(field + " is required.");
        return value.trim();
    }

    public static String maxLength(String value, int max, String field) {
        if (value.length() > max) throw new ValidationException(field + " must be at most " + max + " characters.");
        return value;
    }

    public static String email(String value) {
        String v = required(value, "Email");
        if (!EMAIL.matcher(v).matches()) throw new ValidationException("Email '" + v + "' is not a valid e-mail address.");
        return v;
    }

    public static int intInRange(int value, int min, int max, String field) {
        if (value < min || value > max) throw new ValidationException(field + " must be between " + min + " and " + max + ".");
        return value;
    }

    public static int parseInt(String text, String field) {
        try {
            return Integer.parseInt(text.trim());
        } catch (RuntimeException e) {
            throw new ValidationException(field + " must be a whole number.");
        }
    }

    public static String password(String value) {
        if (value == null || value.length() < 6) throw new ValidationException("Password must be at least 6 characters.");
        return value;
    }
}
