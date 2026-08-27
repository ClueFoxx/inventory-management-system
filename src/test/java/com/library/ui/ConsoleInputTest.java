package com.library.ui;

import com.library.exception.EndOfInputException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link ConsoleInput}, the class that guards every prompt.
 *
 * <p>{@code ConsoleInput} takes its streams as constructor arguments, so a test
 * can hand it a scripted "keyboard" and read back what the user would have
 * seen - no real console required.
 */
@DisplayName("ConsoleInput")
class ConsoleInputTest {

    private ByteArrayOutputStream captured;

    /** Builds a ConsoleInput that reads the given keystrokes. */
    private ConsoleInput consoleReading(String keystrokes) {
        captured = new ByteArrayOutputStream();
        return new ConsoleInput(
                new ByteArrayInputStream(keystrokes.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(captured, true, StandardCharsets.UTF_8));
    }

    /** Everything the program printed while the test ran. */
    private String output() {
        return captured.toString(StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("trims the line the user typed")
    void shouldTrimInput() {
        ConsoleInput input = consoleReading("   Effective Java   \n");

        assertEquals("Effective Java", input.readLine("Title: "));
        assertTrue(output().contains("Title: "), "the prompt should be printed");
    }

    @Test
    @DisplayName("keeps asking until the answer is a number inside the range")
    void shouldRepromptUntilNumberIsInRange() {
        ConsoleInput input = consoleReading("abc\n\n99\n-4\n5\n");

        assertEquals(5, input.readIntInRange("Choose (1-7): ", 1, 7));

        String shown = output();
        assertTrue(shown.contains("is not a number"), shown);
        assertTrue(shown.contains("between 1 and 7"), shown);
    }

    @Test
    @DisplayName("accepts yes and no in any capitalisation and re-asks otherwise")
    void shouldReadYesAndNoAnswers() {
        assertTrue(consoleReading("maybe\nY\n").readYesNo("Sure? "));
        assertFalse(consoleReading("no thanks\n").readYesNo("Sure? "));
        assertTrue(consoleReading("yes\n").readYesNo("Sure? "));
    }

    @Test
    @DisplayName("signals end of input instead of crashing when the stream closes")
    void shouldThrowEndOfInputExceptionWhenStreamEnds() {
        assertThrows(EndOfInputException.class, () -> consoleReading("").readLine("Title: "));
        assertThrows(EndOfInputException.class, () -> consoleReading("abc\n").readIntInRange("Choose: ", 1, 7));
    }
}
