package com.library.model;

import com.library.TestBooks;
import com.library.exception.ValidationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Year;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the {@link Book} entity.
 *
 * <p>The entity validates in its constructor and in every setter, so these
 * tests are what prove an invalid {@code Book} can never be created - a
 * guarantee the repository and the service both rely on.
 */
@DisplayName("Book entity")
class BookTest {

    @Test
    @DisplayName("stores all four properties when the data is valid")
    void shouldCreateBookWithValidData() throws ValidationException {
        Book book = new Book(TestBooks.EFFECTIVE_JAVA_ISBN13, "Effective Java", "Joshua Bloch", 2018);

        assertEquals(TestBooks.EFFECTIVE_JAVA_ISBN13, book.getIsbn());
        assertEquals("Effective Java", book.getTitle());
        assertEquals("Joshua Bloch", book.getAuthor());
        assertEquals(2018, book.getPublicationYear());
    }

    @Test
    @DisplayName("accepts a valid ISBN-10, including the 'X' check digit")
    void shouldAcceptValidIsbn10() throws ValidationException {
        Book digitsOnly = new Book(TestBooks.CHEMISTRY_ISBN10, "Chemistry", "Peter Atkins", 1990);
        Book endingInX = new Book(TestBooks.PRAGMATIC_ISBN10, "The Pragmatic Programmer", "Andrew Hunt", 1999);

        assertEquals("0306406152", digitsOnly.getIsbn());
        assertEquals("020161622X", endingInX.getIsbn());
    }

    @Test
    @DisplayName("normalises a formatted ISBN so spellings collapse to one key")
    void shouldNormaliseFormattedIsbn() throws ValidationException {
        Book hyphenated = new Book("978-0-13-468599-1", "Effective Java", "Joshua Bloch", 2018);
        Book spaced = new Book("978 0 13 468599 1", "Effective Java", "Joshua Bloch", 2018);
        Book lowercaseX = new Book("0-8044-2957-x", "Pnin", "Vladimir Nabokov", 1957);

        assertEquals(TestBooks.EFFECTIVE_JAVA_ISBN13, hyphenated.getIsbn());
        assertEquals(TestBooks.EFFECTIVE_JAVA_ISBN13, spaced.getIsbn());
        assertEquals("080442957X", lowercaseX.getIsbn(), "the check digit should be stored upper-case");
    }

    @Test
    @DisplayName("trims surrounding whitespace from the title and author")
    void shouldTrimTitleAndAuthor() throws ValidationException {
        Book book = new Book(TestBooks.CLEAN_CODE_ISBN13, "  Clean Code  ", "  Robert C. Martin ", 2008);

        assertEquals("Clean Code", book.getTitle());
        assertEquals("Robert C. Martin", book.getAuthor());
    }

    @ParameterizedTest(name = "ISBN \"{0}\" is rejected")
    @DisplayName("rejects a malformed ISBN")
    @ValueSource(strings = {
            TestBooks.BAD_CHECKSUM_ISBN10,   // right length, wrong check digit
            TestBooks.BAD_CHECKSUM_ISBN13,   // right length, wrong check digit
            "97801346859",                   // 11 characters: neither 10 nor 13
            "978013468599A",                 // a letter where ISBN-13 allows digits only
            "   "                            // blank
    })
    void shouldRejectInvalidIsbn(String isbn) {
        ValidationException thrown = assertThrows(ValidationException.class,
                () -> new Book(isbn, "Some Title", "Some Author", 2020));

        assertEquals("ISBN", thrown.getField());
    }

    @ParameterizedTest(name = "title [{0}] is rejected")
    @DisplayName("rejects a blank title")
    @NullSource
    @ValueSource(strings = {"", "   ", "\t"})
    void shouldRejectBlankTitle(String title) {
        ValidationException thrown = assertThrows(ValidationException.class,
                () -> new Book(TestBooks.CLEAN_CODE_ISBN13, title, "Robert C. Martin", 2008));

        assertEquals("Title", thrown.getField());
    }

    @ParameterizedTest(name = "author [{0}] is rejected")
    @DisplayName("rejects a blank author")
    @NullSource
    @ValueSource(strings = {"", "   "})
    void shouldRejectBlankAuthor(String author) {
        ValidationException thrown = assertThrows(ValidationException.class,
                () -> new Book(TestBooks.CLEAN_CODE_ISBN13, "Clean Code", author, 2008));

        assertEquals("Author", thrown.getField());
    }

    @Test
    @DisplayName("rejects a publication year outside the accepted range")
    void shouldRejectInvalidPublicationYear() {
        int tooFarAhead = Year.now().getValue() + 2;

        assertThrows(ValidationException.class,
                () -> new Book(TestBooks.CLEAN_CODE_ISBN13, "Clean Code", "Robert C. Martin", 1449));
        assertThrows(ValidationException.class,
                () -> new Book(TestBooks.CLEAN_CODE_ISBN13, "Clean Code", "Robert C. Martin", tooFarAhead));
    }

    @Test
    @DisplayName("accepts the years at both ends of the accepted range")
    void shouldAcceptBoundaryPublicationYears() throws ValidationException {
        int latestAllowed = Year.now().getValue() + 1;

        Book oldest = new Book(TestBooks.CLEAN_CODE_ISBN13, "Gutenberg Bible", "Johannes Gutenberg", 1450);
        Book newest = new Book(TestBooks.HEAD_FIRST_ISBN13, "Next Year's Book", "A Publisher", latestAllowed);

        assertEquals(1450, oldest.getPublicationYear());
        assertEquals(latestAllowed, newest.getPublicationYear());
    }

    @Test
    @DisplayName("keeps the previous value when a setter rejects the new one")
    void shouldKeepOldValueWhenSetterRejectsInput() {
        Book book = TestBooks.effectiveJava();

        assertThrows(ValidationException.class, () -> book.setTitle("   "));
        assertThrows(ValidationException.class, () -> book.setAuthor(null));
        assertThrows(ValidationException.class, () -> book.setPublicationYear(1200));

        assertEquals("Effective Java", book.getTitle());
        assertEquals("Joshua Bloch", book.getAuthor());
        assertEquals(2018, book.getPublicationYear());
    }

    @Test
    @DisplayName("treats two books as equal when they share an ISBN")
    void shouldCompareBooksByIsbn() {
        Book original = TestBooks.effectiveJava();
        Book sameIsbnDifferentData = TestBooks.book(
                TestBooks.EFFECTIVE_JAVA_ISBN13, "Effective Java 3rd Edition", "J. Bloch", 2017);
        Book differentIsbn = TestBooks.cleanCode();

        assertEquals(original, sameIsbnDifferentData);
        assertEquals(original.hashCode(), sameIsbnDifferentData.hashCode());
        assertNotEquals(original, differentIsbn);
        assertTrue(original.equals(original));
        assertFalse(original.equals("not a book"));
    }

    @Test
    @DisplayName("prints a readable single-line summary")
    void shouldPrintReadableSummary() {
        String text = TestBooks.effectiveJava().toString();

        assertTrue(text.contains("Effective Java"), text);
        assertTrue(text.contains("Joshua Bloch"), text);
        assertTrue(text.contains("2018"), text);
        assertTrue(text.contains(TestBooks.EFFECTIVE_JAVA_ISBN13), text);
    }
}
