package com.library.ui;

import com.library.TestBooks;
import com.library.repository.InMemoryBookRepository;
import com.library.service.LibraryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end regression tests for the Week 2 command-line interface.
 *
 * <p>These drive {@link LibraryMenu#run()} with a scripted session, exactly as
 * a user would type it, and check both what was printed and what ended up on
 * the shelf. They are the safety net that proves the Week 3 changes did not
 * alter the behaviour of the existing application.
 */
@DisplayName("LibraryMenu (command-line session)")
class LibraryMenuTest {

    private LibraryService service;
    private ByteArrayOutputStream captured;

    @BeforeEach
    void setUp() {
        service = new LibraryService(new InMemoryBookRepository());
        captured = new ByteArrayOutputStream();
    }

    /** Runs a whole menu session from a scripted set of keystrokes. */
    private String runSession(String keystrokes) {
        PrintStream out = new PrintStream(captured, true, StandardCharsets.UTF_8);
        ConsoleInput input = new ConsoleInput(
                new ByteArrayInputStream(keystrokes.getBytes(StandardCharsets.UTF_8)), out);

        new LibraryMenu(service, input, out).run();
        return captured.toString(StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("walks through add, list and delete from the menu")
    void shouldRunFullCrudSessionFromTheMenu() {
        String output = runSession(String.join("\n",
                "1",                            // add
                TestBooks.EFFECTIVE_JAVA_ISBN13,
                "Effective Java",
                "Joshua Bloch",
                "2018",
                "2",                            // list
                "6",                            // delete
                TestBooks.EFFECTIVE_JAVA_ISBN13,
                "y",                            // confirm
                "7") + "\n");                   // exit

        assertTrue(output.contains("+ Added"), output);
        assertTrue(output.contains("1 book(s) listed."), output);
        assertTrue(output.contains("- Deleted"), output);
        assertTrue(output.contains("Goodbye"), output);
        assertEquals(0, service.count(), "the book should have been deleted");
    }

    @Test
    @DisplayName("re-asks for a field the user typed wrongly, then stores the book")
    void shouldRecoverFromInvalidInputAndStillAddTheBook() {
        String output = runSession(String.join("\n",
                "9",                            // not a menu option
                "1",                            // add
                TestBooks.BAD_CHECKSUM_ISBN10,  // rejected, re-asked
                TestBooks.EFFECTIVE_JAVA_ISBN13,
                "Effective Java",
                "Joshua Bloch",
                "not a year",                   // rejected, re-asked
                "2018",
                "7") + "\n");

        assertTrue(output.contains("between 1 and 7"), output);
        assertTrue(output.contains("check digit"), output);
        assertTrue(output.contains("is not a whole number"), output);
        assertTrue(output.contains("+ Added"), output);
        assertEquals(1, service.count());
    }

    @Test
    @DisplayName("keeps the shelf untouched when the user cancels a delete")
    void shouldNotDeleteWhenUserAnswersNo() {
        String output = runSession(String.join("\n",
                "1",
                TestBooks.CLEAN_CODE_ISBN13,
                "Clean Code",
                "Robert C. Martin",
                "2008",
                "6",
                TestBooks.CLEAN_CODE_ISBN13,
                "n",                            // change of mind
                "7") + "\n");

        assertTrue(output.contains("Delete cancelled"), output);
        assertEquals(1, service.count());
    }

    @Test
    @DisplayName("shuts down cleanly when the input stream closes mid-prompt")
    void shouldExitCleanlyWhenInputEnds() {
        String output = assertDoesNotThrow(() -> runSession("1\n"));

        assertTrue(output.contains("Input ended"), output);
    }
}
