package com.library.ui;

import com.library.exception.BookNotFoundException;
import com.library.exception.DuplicateIsbnException;
import com.library.exception.EndOfInputException;
import com.library.exception.ValidationException;
import com.library.model.Book;
import com.library.service.LibraryService;
import com.library.util.InputValidator;

import java.io.PrintStream;
import java.util.List;

/**
 * The command-line interface: it runs the session, asks the questions and
 * reports what the service did with the answers.
 *
 * <p>Formatting books for the screen belongs to {@link BookPrinter}, and the
 * list of menu options belongs to {@link MenuOption}, so this class is left
 * with one job: the flow of the conversation.
 *
 * <p>Error strategy used throughout:
 * <ul>
 *   <li><b>while typing a field</b> - a {@link ValidationException} is caught
 *       inside {@link #promptUntilValid}, so the user simply retypes that one
 *       field;</li>
 *   <li><b>when the service rejects the whole operation</b> (duplicate ISBN,
 *       unknown ISBN) - the message is printed and the user returns to the
 *       menu with the inventory untouched;</li>
 *   <li><b>end of input</b> - handled once in {@link #run()} so the program
 *       shuts down cleanly instead of crashing.</li>
 * </ul>
 */
public class LibraryMenu {

    private static final String BANNER_RULE = "===========================================";
    private static final String MENU_RULE = "-------------------------------------------";

    /** The accepted range comes from the enum, so it cannot drift out of step. */
    private static final String CHOICE_PROMPT =
            "Choose an option (" + MenuOption.lowestCode() + "-" + MenuOption.highestCode() + "): ";

    private final LibraryService service;
    private final ConsoleInput input;
    private final PrintStream out;
    private final BookPrinter printer;

    public LibraryMenu(LibraryService service, ConsoleInput input, PrintStream out) {
        this.service = service;
        this.input = input;
        this.out = out;
        this.printer = new BookPrinter(out);
    }

    // ==================================================================
    // Main loop
    // ==================================================================

    /**
     * Runs the menu until the user chooses Exit or the input stream ends.
     *
     * <p>The handlers never throw: they report their own problems and return,
     * which keeps this loop short and the session alive.
     */
    public void run() {
        printBanner();
        try {
            while (handleOneChoice()) {
                // keep going until the user picks Exit
            }
            out.println();
            out.println("Goodbye. " + service.count() + " book(s) were on the shelf when you left.");
        } catch (EndOfInputException e) {
            // Ctrl+Z / Ctrl+D, or a piped script that ran out of commands.
            out.println();
            out.println("Input ended - closing the inventory. Goodbye.");
        }
        out.println("(In-memory data is not saved between runs.)");
    }

    /**
     * Shows the menu and carries out a single choice.
     *
     * @return {@code false} once the user has chosen Exit
     */
    private boolean handleOneChoice() {
        printMenu();
        MenuOption option = MenuOption.fromCode(
                input.readIntInRange(CHOICE_PROMPT, MenuOption.lowestCode(), MenuOption.highestCode()));

        // A switch over the enum: adding a constant to MenuOption makes this
        // stop compiling until the new case is handled here too.
        switch (option) {
            case ADD -> handleAdd();
            case LIST -> handleList();
            case FIND -> handleFind();
            case SEARCH -> handleSearch();
            case UPDATE -> handleUpdate();
            case DELETE -> handleDelete();
            case EXIT -> { /* nothing to do; the loop ends below */ }
        }
        return option != MenuOption.EXIT;
    }

    private void printBanner() {
        out.println();
        out.println(BANNER_RULE);
        out.println("   LIBRARY BOOK INVENTORY  (in memory)");
        out.println(BANNER_RULE);
    }

    private void printMenu() {
        out.println();
        out.println(MENU_RULE);
        for (MenuOption option : MenuOption.all()) {
            out.printf(" %d. %s%n", option.code(), option.label());
        }
        out.println(MENU_RULE);
        out.println(" Books on the shelf: " + service.count());
    }

    // ==================================================================
    // CREATE
    // ==================================================================

    /** Collects the four properties, then asks the service to store them. */
    private void handleAdd() {
        out.println();
        out.println("== Add a new book ==   (leave a field blank to cancel)");

        String isbn = promptUntilValid("ISBN (10 or 13 digits, hyphens allowed): ",
                InputValidator::requireIsbn);
        if (isbn == null) {
            printCancelled();
            return;
        }
        String title = promptUntilValid("Title: ", raw -> InputValidator.requireText(raw, "Title"));
        if (title == null) {
            printCancelled();
            return;
        }
        String author = promptUntilValid("Author: ", raw -> InputValidator.requireText(raw, "Author"));
        if (author == null) {
            printCancelled();
            return;
        }
        Integer year = promptUntilValid("Publication year: ", InputValidator::requireYear);
        if (year == null) {
            printCancelled();
            return;
        }

        try {
            Book saved = service.addBook(isbn, title, author, year);
            out.println("  + Added: " + saved);
        } catch (DuplicateIsbnException e) {
            // Expected business rule: the shelf already holds this ISBN.
            printError(e.getMessage());
            out.println("    Use option " + MenuOption.UPDATE.code()
                    + " (Update) to change the existing record.");
        } catch (ValidationException e) {
            // Defensive: each field was already validated while it was typed.
            printError(e.getMessage());
        }
    }

    // ==================================================================
    // READ
    // ==================================================================

    /** Prints every book as a table. */
    private void handleList() {
        out.println();
        out.println("== All books ==");
        printer.printTable(service.listAllBooks());
    }

    /** Looks up a single book by its primary key and shows its detail card. */
    private void handleFind() {
        out.println();
        out.println("== Find a book by ISBN ==   (leave blank to cancel)");

        String isbn = promptUntilValid("ISBN: ", InputValidator::requireIsbn);
        if (isbn == null) {
            printCancelled();
            return;
        }
        try {
            printer.printDetails(service.getByIsbn(isbn));
        } catch (BookNotFoundException | ValidationException e) {
            printError(e.getMessage());
        }
    }

    /** Substring search over title and author. */
    private void handleSearch() {
        out.println();
        out.println("== Search ==   (leave blank to cancel)");

        String keyword = input.readLine("Title or author contains: ");
        if (keyword.isEmpty()) {
            printCancelled();
            return;
        }
        try {
            List<Book> results = service.search(keyword);
            out.println("  " + results.size() + " match(es) for: " + keyword);
            printer.printTable(results);
        } catch (ValidationException e) {
            printError(e.getMessage());
        }
    }

    // ==================================================================
    // UPDATE
    // ==================================================================

    /** Finds the book, collects the edits, then applies them. */
    private void handleUpdate() {
        out.println();
        out.println("== Update a book ==   (leave the ISBN blank to cancel)");

        String isbn = promptUntilValid("ISBN of the book to update: ", InputValidator::requireIsbn);
        if (isbn == null) {
            printCancelled();
            return;
        }

        Book current;
        try {
            current = service.getByIsbn(isbn);
        } catch (BookNotFoundException | ValidationException e) {
            printError(e.getMessage());
            return;
        }

        out.println("  Editing: " + current);
        out.println("  Press Enter to keep the value shown in brackets.");

        BookEdits edits = readEdits(current);
        if (edits == null) {
            return;                      // the year was rejected and already reported
        }
        if (edits.isEmpty()) {
            out.println("  = No changes entered; the book was left as it is.");
            return;
        }
        applyEdits(isbn, edits);
    }

    /**
     * The three editable fields. A {@code null} field means "leave this one
     * alone", which is what the service reads as "do not change".
     */
    private record BookEdits(String title, String author, Integer year) {

        boolean isEmpty() {
            return title == null && author == null && year == null;
        }
    }

    /**
     * Offers each editable field with "Enter = keep".
     *
     * @return the collected edits, or {@code null} if the year could not be
     *         parsed - in which case the problem has already been reported
     */
    private BookEdits readEdits(Book current) {
        String title = emptyToNull(input.readLine("  Title  [" + current.getTitle() + "]: "));
        String author = emptyToNull(input.readLine("  Author [" + current.getAuthor() + "]: "));
        String yearText = emptyToNull(input.readLine("  Year   [" + current.getPublicationYear() + "]: "));

        if (yearText == null) {
            return new BookEdits(title, author, null);
        }
        try {
            // Parsed here so a bad year is reported before anything is written.
            return new BookEdits(title, author, InputValidator.requireYear(yearText));
        } catch (ValidationException e) {
            printError(e.getMessage() + " Nothing was changed.");
            return null;
        }
    }

    /** Hands the edits to the service and reports the outcome. */
    private void applyEdits(String isbn, BookEdits edits) {
        try {
            Book updated = service.updateBook(isbn, edits.title(), edits.author(), edits.year());
            out.println("  * Updated: " + updated);
        } catch (BookNotFoundException | ValidationException e) {
            printError(e.getMessage() + " Nothing was changed.");
        }
    }

    // ==================================================================
    // DELETE
    // ==================================================================

    /** Shows the record first and asks for confirmation - deletion is final. */
    private void handleDelete() {
        out.println();
        out.println("== Delete a book ==   (leave blank to cancel)");

        String isbn = promptUntilValid("ISBN of the book to delete: ", InputValidator::requireIsbn);
        if (isbn == null) {
            printCancelled();
            return;
        }

        try {
            Book target = service.getByIsbn(isbn);
            out.println("  About to delete: " + target);
            if (!input.readYesNo("  Are you sure? (y/n): ")) {
                out.println("  = Delete cancelled; the book is still on the shelf.");
                return;
            }
            Book removed = service.deleteBook(isbn);
            out.println("  - Deleted: " + removed);
        } catch (BookNotFoundException | ValidationException e) {
            printError(e.getMessage());
        }
    }

    // ==================================================================
    // Prompting
    // ==================================================================

    /**
     * Turns one line of raw input into a validated value, or explains why it
     * cannot. The {@link InputValidator} methods fit this shape directly.
     */
    @FunctionalInterface
    private interface InputParser<T> {
        T parse(String raw) throws ValidationException;
    }

    /**
     * Asks for one field, re-asking until the answer is acceptable.
     *
     * <p>This replaces three near-identical loops - one for ISBNs, one for text
     * and one for years - which differed only in the validator they called and
     * were otherwise copies of each other.
     *
     * @param prompt what to show the user
     * @param parser the rule the answer has to satisfy
     * @return the validated value, or {@code null} if the user pressed Enter on
     *         a blank line to cancel
     */
    private <T> T promptUntilValid(String prompt, InputParser<T> parser) {
        while (true) {
            String raw = input.readLine(prompt);
            if (raw.isEmpty()) {
                return null;
            }
            try {
                return parser.parse(raw);
            } catch (ValidationException e) {
                printError(e.getMessage());
            }
        }
    }

    // ==================================================================
    // Small output helpers
    // ==================================================================

    /** Every user-facing problem is reported through here, in one shape. */
    private void printError(String message) {
        out.println("  ! " + message);
    }

    private void printCancelled() {
        out.println("  = Cancelled; back to the menu.");
    }

    /** Blank input means "no value given"; the rest of the code prefers null for that. */
    private static String emptyToNull(String value) {
        return value.isEmpty() ? null : value;
    }
}
