package com.library.exception;

/**
 * Thrown when an operation targets an ISBN that is not present in the
 * inventory (read / update / delete of a book that was never added, or that
 * has already been removed).
 */
public class BookNotFoundException extends Exception {

    /** Version tag for Java serialization; exceptions inherit Serializable. */
    private static final long serialVersionUID = 1L;

    /** The ISBN that could not be located, kept so callers can report it. */
    private final String isbn;

    public BookNotFoundException(String isbn) {
        super("No book found with ISBN " + isbn + ".");
        this.isbn = isbn;
    }

    public String getIsbn() {
        return isbn;
    }
}
