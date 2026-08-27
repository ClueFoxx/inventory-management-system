package com.library;

import com.library.exception.ValidationException;
import com.library.model.Book;

/**
 * Shared fixture data for the test suite.
 *
 * <p>Every ISBN below is a real number with a correct check digit, so the tests
 * exercise the validator with data a librarian could actually type. Keeping
 * them in one place stops the same literals being copied into four test classes
 * and makes it obvious which values are meant to be valid.
 */
public final class TestBooks {

    // ---- valid ISBNs -------------------------------------------------
    public static final String EFFECTIVE_JAVA_ISBN13 = "9780134685991";
    public static final String CLEAN_CODE_ISBN13 = "9780132350884";
    public static final String HEAD_FIRST_ISBN13 = "9780596009205";
    public static final String PRAGMATIC_ISBN10 = "020161622X";
    public static final String CHEMISTRY_ISBN10 = "0306406152";

    // ---- invalid ISBNs -----------------------------------------------
    /** Ten digits, but the ISBN-10 check digit does not add up. */
    public static final String BAD_CHECKSUM_ISBN10 = "1234567890";
    /** Effective Java with the final digit changed, so the checksum fails. */
    public static final String BAD_CHECKSUM_ISBN13 = "9780134685990";

    private TestBooks() {
        // fixture holder, not instantiable
    }

    /**
     * Builds a book without forcing every test to handle the checked
     * {@link ValidationException}.
     *
     * @throws IllegalStateException if the fixture data itself is invalid,
     *         which would be a bug in the test, not in the application
     */
    public static Book book(String isbn, String title, String author, int year) {
        try {
            return new Book(isbn, title, author, year);
        } catch (ValidationException e) {
            throw new IllegalStateException("Invalid fixture data: " + e.getMessage(), e);
        }
    }

    /** The book used whenever a test just needs "some valid book". */
    public static Book effectiveJava() {
        return book(EFFECTIVE_JAVA_ISBN13, "Effective Java", "Joshua Bloch", 2018);
    }

    public static Book cleanCode() {
        return book(CLEAN_CODE_ISBN13, "Clean Code", "Robert C. Martin", 2008);
    }

    public static Book pragmaticProgrammer() {
        return book(PRAGMATIC_ISBN10, "The Pragmatic Programmer", "Andrew Hunt", 1999);
    }
}
