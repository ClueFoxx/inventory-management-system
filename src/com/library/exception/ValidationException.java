package com.library.exception;

/**
 * Thrown when a value supplied by the user does not satisfy the rules of the
 * domain (blank title, malformed ISBN, impossible publication year, ...).
 *
 * <p>It is a <em>checked</em> exception on purpose: bad user input is an
 * expected, recoverable event in a menu-driven program, so every call site is
 * forced to decide how to recover (normally: print the message and re-prompt).
 */
public class ValidationException extends Exception {

    /** Version tag for Java serialization; exceptions inherit Serializable. */
    private static final long serialVersionUID = 1L;

    /** The name of the field that failed validation, e.g. {@code "ISBN"}. */
    private final String field;

    /**
     * @param field   human readable name of the offending field
     * @param message explanation shown to the user
     */
    public ValidationException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
