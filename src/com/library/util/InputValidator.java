package com.library.util;

import com.library.exception.ValidationException;

import java.time.Year;

/**
 * Central place for every validation rule of the application.
 *
 * <p>Keeping the rules here (instead of scattering {@code if} statements over
 * the UI) means the console layer, the service layer and any future layer
 * (REST controller, GUI, ...) all reject exactly the same bad data.
 *
 * <p>The class is {@code final} with a private constructor because it is a
 * pure utility holder: it has no state and must never be instantiated.
 */
public final class InputValidator {

    /** Roughly the age of the printing press - anything older is a typo. */
    public static final int EARLIEST_YEAR = 1450;

    /** Longest title/author we are willing to store, keeps the table readable. */
    public static final int MAX_TEXT_LENGTH = 120;

    private InputValidator() {
        // utility class - not meant to be instantiated
    }

    /**
     * Validates a free-text field such as a title or an author name.
     *
     * @param raw       the raw value typed by the user (may be {@code null})
     * @param fieldName label used in the error message
     * @return the value with leading/trailing whitespace removed
     * @throws ValidationException if the text is blank or unreasonably long
     */
    public static String requireText(String raw, String fieldName) throws ValidationException {
        if (raw == null || raw.trim().isEmpty()) {
            throw new ValidationException(fieldName, fieldName + " cannot be empty.");
        }
        String trimmed = raw.trim();
        if (trimmed.length() > MAX_TEXT_LENGTH) {
            throw new ValidationException(fieldName,
                    fieldName + " cannot be longer than " + MAX_TEXT_LENGTH + " characters.");
        }
        return trimmed;
    }

    /**
     * Validates and normalises an ISBN.
     *
     * <p>Flow: strip the cosmetic separators the user may have typed
     * ({@code 978-0-13-468599-1}) -> check the length -> check that every
     * character is legal -> verify the check digit with the official ISBN-10 /
     * ISBN-13 algorithms. The value that comes back is digits only (plus a
     * possible trailing {@code X}) and upper-case, so two spellings of the same
     * ISBN always collapse to the same inventory key.
     *
     * @param raw the ISBN as typed by the user
     * @return the normalised ISBN, safe to use as a map key
     * @throws ValidationException if the ISBN is malformed or its check digit is wrong
     */
    public static String requireIsbn(String raw) throws ValidationException {
        if (raw == null || raw.trim().isEmpty()) {
            throw new ValidationException("ISBN", "ISBN cannot be empty.");
        }
        // Remove the separators humans use; they carry no information.
        String isbn = raw.trim().replace("-", "").replace(" ", "").toUpperCase();

        if (isbn.length() != 10 && isbn.length() != 13) {
            throw new ValidationException("ISBN",
                    "ISBN must have 10 or 13 digits (found " + isbn.length() + ").");
        }
        if (isbn.length() == 10) {
            validateIsbn10(isbn);
        } else {
            validateIsbn13(isbn);
        }
        return isbn;
    }

    /**
     * ISBN-10 rule: positions 1..9 are digits, position 10 is a digit or 'X'
     * (meaning 10), and {@code sum(position * value)} must be divisible by 11.
     */
    private static void validateIsbn10(String isbn) throws ValidationException {
        int sum = 0;
        for (int i = 0; i < 10; i++) {
            char c = isbn.charAt(i);
            int value;
            if (c >= '0' && c <= '9') {
                value = c - '0';
            } else if (c == 'X' && i == 9) {
                value = 10;                       // 'X' is only legal as the check digit
            } else {
                throw new ValidationException("ISBN",
                        "'" + c + "' is not valid in an ISBN-10 (digits only, 'X' allowed as last character).");
            }
            sum += value * (i + 1);
        }
        if (sum % 11 != 0) {
            throw new ValidationException("ISBN",
                    "ISBN-10 check digit is wrong - please re-check the number.");
        }
    }

    /**
     * ISBN-13 rule: 13 digits weighted 1,3,1,3,... and the total must be
     * divisible by 10.
     */
    private static void validateIsbn13(String isbn) throws ValidationException {
        int sum = 0;
        for (int i = 0; i < 13; i++) {
            char c = isbn.charAt(i);
            if (c < '0' || c > '9') {
                throw new ValidationException("ISBN",
                        "'" + c + "' is not valid in an ISBN-13 (digits only).");
            }
            int value = c - '0';
            sum += (i % 2 == 0) ? value : value * 3;
        }
        if (sum % 10 != 0) {
            throw new ValidationException("ISBN",
                    "ISBN-13 check digit is wrong - please re-check the number.");
        }
    }

    /**
     * Validates a publication year that has already been parsed into an int.
     *
     * <p>The upper bound is "next year" rather than "this year" because
     * publishers routinely print a forward-dated year on books released late
     * in the calendar year.
     */
    public static int requireYear(int year) throws ValidationException {
        int maxYear = Year.now().getValue() + 1;
        if (year < EARLIEST_YEAR || year > maxYear) {
            throw new ValidationException("Publication year",
                    "Publication year must be between " + EARLIEST_YEAR + " and " + maxYear + ".");
        }
        return year;
    }

    /**
     * Parses <em>and</em> validates a publication year typed as text.
     *
     * @throws ValidationException if the text is not an integer or is out of range
     */
    public static int requireYear(String raw) throws ValidationException {
        if (raw == null || raw.trim().isEmpty()) {
            throw new ValidationException("Publication year", "Publication year cannot be empty.");
        }
        try {
            // Integer.parseInt is the single point where text becomes a number,
            // so it is also the single point where a typo can be caught.
            return requireYear(Integer.parseInt(raw.trim()));
        } catch (NumberFormatException e) {
            throw new ValidationException("Publication year",
                    "'" + raw.trim() + "' is not a whole number.");
        }
    }
}
