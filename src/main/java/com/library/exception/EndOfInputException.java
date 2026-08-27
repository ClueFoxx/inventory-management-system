package com.library.exception;

/**
 * Signals that the input stream ran out of data - the user pressed Ctrl+Z
 * (Windows) / Ctrl+D (Linux, macOS), or the program was fed a script such as
 * {@code java com.library.Main < commands.txt} and the script ended.
 *
 * <p>Unchecked on purpose: it can be thrown by any prompt anywhere in the UI,
 * and it is handled once, at the top of the menu loop, where the program shuts
 * down cleanly instead of crashing with a {@code NoSuchElementException}.
 */
public class EndOfInputException extends RuntimeException {

    /** Version tag for Java serialization; exceptions inherit Serializable. */
    private static final long serialVersionUID = 1L;

    public EndOfInputException() {
        super("Input stream closed.");
    }
}
