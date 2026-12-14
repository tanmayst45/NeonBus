package com.busbook.util;

import com.busbook.exception.ValidationException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

public final class Validation {
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private Validation() {}

    public static String require(String v, String label) throws ValidationException {
        if (v == null || v.isBlank()) throw new ValidationException(label + " is required");
        return v.trim();
    }
    public static String email(String v) throws ValidationException {
        String e = require(v, "Email").toLowerCase();
        if (!EMAIL.matcher(e).matches()) throw new ValidationException("Please enter a valid email address");
        return e;
    }
    public static String phone(String v) throws ValidationException {
        String d = require(v, "Mobile number").replaceAll("[\\s-]", "").replaceFirst("^(\\+91|0)", "");
        if (!d.matches("[0-9]{10}")) throw new ValidationException("Enter a valid 10-digit mobile number");
        return d;
    }
    /** Exception translation: DateTimeParseException -> our ValidationException (with the cause chained). */
    public static LocalDate travelDate(String v) throws ValidationException {
        try {
            LocalDate d = LocalDate.parse(require(v, "Travel date"));
            if (d.isBefore(LocalDate.now())) throw new ValidationException("Travel date cannot be in the past");
            if (d.isAfter(LocalDate.now().plusDays(60))) throw new ValidationException("Bookings open only 60 days ahead");
            return d;
        } catch (DateTimeParseException ex) {
            ValidationException ve = new ValidationException("Date must look like 2026-12-25");
            ve.initCause(ex);
            throw ve;
        }
    }
}
