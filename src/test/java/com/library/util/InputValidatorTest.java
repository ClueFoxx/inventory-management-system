package com.library.util;

import com.library.TestBooks;
import com.library.exception.ValidationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Year;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link InputValidator}, the class that holds every validation rule.
 *
 * <p>These are the lowest-level tests in the suite: if a rule is wrong here,
 * the entity, the service and the console all inherit the same mistake.
 */
@DisplayName("InputValidator")
class InputValidatorTest {

    @ParameterizedTest(name = "\"{0}\" is a valid ISBN")
    @DisplayName("accepts real ISBN-10 and ISBN-13 numbers")
    @ValueSource(strings = {
            TestBooks.EFFECTIVE_JAVA_ISBN13,
            TestBooks.CLEAN_CODE_ISBN13,
            TestBooks.PRAGMATIC_ISBN10,
            TestBooks.CHEMISTRY_ISBN10
    })
    void shouldAcceptValidIsbn(String isbn) throws ValidationException {
        assertEquals(isbn, InputValidator.requireIsbn(isbn));
    }

    @Test
    @DisplayName("strips hyphens and spaces before checking the ISBN")
    void shouldNormaliseFormattedIsbn() throws ValidationException {
        assertEquals(TestBooks.EFFECTIVE_JAVA_ISBN13, InputValidator.requireIsbn("978-0-13-468599-1"));
        assertEquals(TestBooks.EFFECTIVE_JAVA_ISBN13, InputValidator.requireIsbn("  978 0 13 468599 1  "));
        assertEquals("020161622X", InputValidator.requireIsbn("0-201-61622-x"));
    }

    @ParameterizedTest(name = "\"{0}\" is rejected")
    @DisplayName("rejects an ISBN whose check digit does not add up")
    @ValueSource(strings = {TestBooks.BAD_CHECKSUM_ISBN10, TestBooks.BAD_CHECKSUM_ISBN13})
    void shouldRejectWrongCheckDigit(String isbn) {
        ValidationException thrown = assertThrows(ValidationException.class,
                () -> InputValidator.requireIsbn(isbn));

        assertTrue(thrown.getMessage().toLowerCase().contains("check digit"), thrown.getMessage());
    }

    @Test
    @DisplayName("rejects an ISBN of the wrong length and reports the length found")
    void shouldRejectIsbnOfWrongLength() {
        ValidationException thrown = assertThrows(ValidationException.class,
                () -> InputValidator.requireIsbn("12345"));

        assertEquals("ISBN", thrown.getField());
        assertTrue(thrown.getMessage().contains("5"), thrown.getMessage());
    }

    @Test
    @DisplayName("rejects a null or blank ISBN without throwing NullPointerException")
    void shouldRejectMissingIsbn() {
        assertThrows(ValidationException.class, () -> InputValidator.requireIsbn(null));
        assertThrows(ValidationException.class, () -> InputValidator.requireIsbn(""));
        assertThrows(ValidationException.class, () -> InputValidator.requireIsbn("    "));
    }

    @Test
    @DisplayName("accepts text at the length limit and rejects text past it")
    void shouldEnforceTextLengthBoundary() throws ValidationException {
        String atLimit = repeat("a", InputValidator.MAX_TEXT_LENGTH);
        String pastLimit = repeat("a", InputValidator.MAX_TEXT_LENGTH + 1);

        assertEquals(atLimit, InputValidator.requireText(atLimit, "Title"));
        assertThrows(ValidationException.class, () -> InputValidator.requireText(pastLimit, "Title"));
    }

    @Test
    @DisplayName("names the failing field so the console can point at it")
    void shouldReportFieldNameOnFailure() {
        ValidationException thrown = assertThrows(ValidationException.class,
                () -> InputValidator.requireText("  ", "Author"));

        assertEquals("Author", thrown.getField());
        assertTrue(thrown.getMessage().startsWith("Author"), thrown.getMessage());
    }

    @Test
    @DisplayName("rejects a year typed as letters instead of digits")
    void shouldRejectNonNumericYear() {
        assertThrows(ValidationException.class, () -> InputValidator.requireYear("two thousand"));
        assertThrows(ValidationException.class, () -> InputValidator.requireYear("2018.5"));
        assertThrows(ValidationException.class, () -> InputValidator.requireYear(""));
        assertThrows(ValidationException.class, () -> InputValidator.requireYear((String) null));
    }

    @Test
    @DisplayName("accepts the first and last year of the accepted range")
    void shouldEnforceYearBoundaries() throws ValidationException {
        int latestAllowed = Year.now().getValue() + 1;

        assertEquals(InputValidator.EARLIEST_YEAR,
                InputValidator.requireYear(InputValidator.EARLIEST_YEAR));
        assertEquals(latestAllowed, InputValidator.requireYear(latestAllowed));

        assertThrows(ValidationException.class,
                () -> InputValidator.requireYear(InputValidator.EARLIEST_YEAR - 1));
        assertThrows(ValidationException.class,
                () -> InputValidator.requireYear(latestAllowed + 1));
    }

    @Test
    @DisplayName("parses a year that is padded with spaces")
    void shouldParsePaddedYear() throws ValidationException {
        assertEquals(2018, InputValidator.requireYear("  2018  "));
    }

    /** Small helper: String.repeat() only exists from Java 11 onwards. */
    private static String repeat(String text, int times) {
        StringBuilder builder = new StringBuilder(text.length() * times);
        for (int i = 0; i < times; i++) {
            builder.append(text);
        }
        return builder.toString();
    }
}
