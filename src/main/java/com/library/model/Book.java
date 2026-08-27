package com.library.model;

import com.library.exception.ValidationException;
import com.library.util.InputValidator;

/**
 * The core entity of the application: one book on the library's shelf.
 *
 * <p>Properties:
 * <ul>
 *   <li>{@code isbn}            - identity of the book, immutable once created</li>
 *   <li>{@code title}           - mutable, may be corrected via "Update"</li>
 *   <li>{@code author}          - mutable</li>
 *   <li>{@code publicationYear} - mutable</li>
 * </ul>
 *
 * <p>Design note: the constructor and every setter validate through
 * {@link InputValidator}, so a {@code Book} instance can never exist in an
 * invalid state. That is why the rest of the program (repository, service,
 * console) can treat any {@code Book} it receives as trustworthy.
 */
public class Book {

    /**
     * Primary key. Declared {@code final} because the repository indexes books
     * by ISBN - letting it change would silently corrupt that index.
     */
    private final String isbn;

    private String title;
    private String author;
    private int publicationYear;

    /**
     * Creates a validated book.
     *
     * @param isbn            ISBN-10 or ISBN-13, with or without hyphens
     * @param title           non-blank title
     * @param author          non-blank author name
     * @param publicationYear year between 1450 and next year
     * @throws ValidationException if any argument breaks the rules above
     */
    public Book(String isbn, String title, String author, int publicationYear)
            throws ValidationException {
        // Validation happens first so a half-built object is never published.
        this.isbn = InputValidator.requireIsbn(isbn);
        this.title = InputValidator.requireText(title, "Title");
        this.author = InputValidator.requireText(author, "Author");
        this.publicationYear = InputValidator.requireYear(publicationYear);
    }

    /**
     * Copy constructor: builds an independent snapshot of another book.
     *
     * <p>The repository uses it to hand out copies instead of the objects it
     * stores, so a caller that edits the book it received cannot quietly
     * change the inventory (Week 3, BUG-02).
     *
     * <p>No validation is required: {@code other} was validated when it was
     * built, so a copy of it is valid by construction.
     */
    public Book(Book other) {
        this.isbn = other.isbn;
        this.title = other.title;
        this.author = other.author;
        this.publicationYear = other.publicationYear;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitle() {
        return title;
    }

    /** @throws ValidationException if the new title is blank or too long */
    public void setTitle(String title) throws ValidationException {
        this.title = InputValidator.requireText(title, "Title");
    }

    public String getAuthor() {
        return author;
    }

    /** @throws ValidationException if the new author is blank or too long */
    public void setAuthor(String author) throws ValidationException {
        this.author = InputValidator.requireText(author, "Author");
    }

    public int getPublicationYear() {
        return publicationYear;
    }

    /** @throws ValidationException if the year is outside the accepted range */
    public void setPublicationYear(int publicationYear) throws ValidationException {
        this.publicationYear = InputValidator.requireYear(publicationYear);
    }

    /**
     * Two books are the same book when they share an ISBN - the other fields
     * are just descriptive data that a correction may change.
     *
     * <p>Overriding {@code equals}/{@code hashCode} consistently is what lets
     * {@code Book} behave correctly inside {@code HashSet}/{@code HashMap}.
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        // Pattern matching for instanceof: tests the type and binds the cast
        // variable in one step.
        return other instanceof Book book && isbn.equals(book.isbn);
    }

    @Override
    public int hashCode() {
        // Delegating to the key's own hash keeps this consistent with equals.
        // Objects.hash(isbn) would allocate a varargs array on every call.
        return isbn.hashCode();
    }

    /** Single-line form used in log-style messages and confirmations. */
    @Override
    public String toString() {
        return String.format("%s by %s (%d) [ISBN %s]", title, author, publicationYear, isbn);
    }
}
