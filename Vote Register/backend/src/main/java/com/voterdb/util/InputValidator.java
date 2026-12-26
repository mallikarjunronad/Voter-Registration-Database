package com.voterdb.util;

import java.time.LocalDate;
import java.time.Period;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Central validation rules for Voter Registration domain inputs.
 */
public final class InputValidator {

    private static final Pattern CARD_NO_PATTERN = Pattern.compile("^[A-Za-z0-9-]{4,30}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9]{10,15}$");
    private static final Set<String> VALID_GENDERS = Set.of("Male", "Female", "Other");
    private static final Set<String> VALID_STATUSES = Set.of("Active", "Inactive");

    private InputValidator() {
        // Utility class
    }

    public static void requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " cannot be empty.");
        }
    }

    public static String normalizeCardNo(String cardNo) {
        requireNonBlank(cardNo, "Voter Card Number");
        String trimmed = cardNo.trim().toUpperCase();
        if (!CARD_NO_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException(
                "Voter Card Number must be 4-30 characters using letters, digits, or hyphens (e.g., IND-KA-1011)."
            );
        }
        return trimmed;
    }

    public static void validateAge18OrOlder(LocalDate dob) {
        if (dob == null) {
            throw new ValidationException("Date of birth is required.");
        }
        LocalDate today = LocalDate.now();
        if (dob.isAfter(today)) {
            throw new ValidationException("Date of birth cannot be in the future.");
        }
        int age = Period.between(dob, today).getYears();
        if (age < 18) {
            throw new ValidationException(
                "Voter must be at least 18 years old. Calculated age: " + age + " year(s)."
            );
        }
    }

    public static String normalizeGender(String gender) {
        requireNonBlank(gender, "Gender");
        for (String valid : VALID_GENDERS) {
            if (valid.equalsIgnoreCase(gender.trim())) {
                return valid;
            }
        }
        throw new ValidationException("Gender must be one of: Male, Female, Other.");
    }

    public static String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return "Active";
        }
        for (String valid : VALID_STATUSES) {
            if (valid.equalsIgnoreCase(status.trim())) {
                return valid;
            }
        }
        throw new ValidationException("Status must be either Active or Inactive.");
    }

    public static String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String trimmed = phone.trim();
        if (!PHONE_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException("Phone number must contain 10 to 15 digits only.");
        }
        return trimmed;
    }
}
