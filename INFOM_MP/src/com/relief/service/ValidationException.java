package com.relief.service;

/** A problem the user can fix (bad input or a business rule), not a system fault. */
public class ValidationException extends Exception {
    private static final long serialVersionUID = 1L;
    public ValidationException(String message) { super(message); }
}
