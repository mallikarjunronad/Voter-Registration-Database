package com.voterdb.util;

/**
 * Thrown when business or input validation fails before reaching the database.
 */
public class ValidationException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
