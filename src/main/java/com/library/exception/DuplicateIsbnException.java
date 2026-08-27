package com.library.exception;

/**
 * Thrown when a new book is added with an ISBN that is already on the shelf.
 *
 * <p>The ISBN is the primary key of the inventory, so allowing duplicates
 * would make "update book X" and "delete book X" ambiguous.
 */
public class DuplicateIsbnException extends Exception {

    /** Version tag for Java serialization; exceptions inherit Serializable. */
    private static final long serialVersionUID = 1L;

    private final String isbn;

    public DuplicateIsbnException(String isbn) {
        super("A book with ISBN " + isbn + " is already in the inventory.");
        this.isbn = isbn;
    }

    public String getIsbn() {
        return isbn;
    }
}
