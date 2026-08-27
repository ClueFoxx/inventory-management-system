package com.library.ui;

import com.library.exception.EndOfInputException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.UncheckedIOException;

/**
 * Thin, defensive wrapper around the keyboard.
 *
 * <p>Every prompt in the program goes through this class so that the three
 * awkward cases are handled in exactly one place:
 * <ul>
 *   <li>the user types nothing (blank line),</li>
 *   <li>the user types something that is not a number,</li>
 *   <li>the stream ends (Ctrl+Z / Ctrl+D, or a piped script running out).</li>
 * </ul>
 *
 * <p>A {@link BufferedReader} is used instead of {@code Scanner} because
 * {@code readLine()} always consumes exactly one whole line - the classic
 * {@code Scanner.nextInt()} bug, where a stray newline is left behind and the
 * next prompt is skipped, simply cannot happen here.
 */
public class ConsoleInput {

    private final BufferedReader reader;
    private final PrintStream out;

    public ConsoleInput(InputStream in, PrintStream out) {
        this.reader = new BufferedReader(new InputStreamReader(in));
        this.out = out;
    }

    /**
     * Prints a prompt and returns one line of trimmed input.
     *
     * @return the line the user typed, trimmed; possibly empty
     * @throws EndOfInputException if there is no more input to read
     */
    public String readLine(String prompt) {
        out.print(prompt);
        out.flush();
        try {
            String line = reader.readLine();
            if (line == null) {
                // End of stream: nothing more will ever arrive on this reader.
                throw new EndOfInputException();
            }
            return line.trim();
        } catch (IOException e) {
            // Reading the console should not fail; if it does the program
            // cannot continue, so wrap it rather than pretend to recover.
            throw new UncheckedIOException("Could not read from the console.", e);
        }
    }

    /**
     * Keeps asking until the user types a whole number inside the given range.
     * Used for the menu, where anything else is simply a mistake to correct.
     *
     * @param min lowest accepted value (inclusive)
     * @param max highest accepted value (inclusive)
     */
    public int readIntInRange(String prompt, int min, int max) {
        while (true) {
            String raw = readLine(prompt);
            try {
                int value = Integer.parseInt(raw);
                if (value < min || value > max) {
                    out.println("  ! Please enter a number between " + min + " and " + max + ".");
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                // Not a number at all - explain and loop instead of crashing.
                out.println("  ! '" + raw + "' is not a number. Please enter " + min + "-" + max + ".");
            }
        }
    }

    /**
     * Asks a yes/no question. Anything starting with 'y' is a yes, anything
     * starting with 'n' is a no, everything else is re-asked.
     */
    public boolean readYesNo(String prompt) {
        while (true) {
            String raw = readLine(prompt).toLowerCase();
            if (raw.startsWith("y")) {
                return true;
            }
            if (raw.startsWith("n")) {
                return false;
            }
            out.println("  ! Please answer 'y' or 'n'.");
        }
    }
}
