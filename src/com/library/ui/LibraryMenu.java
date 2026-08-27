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
 * The command-line interface: menu, prompts, tables and error messages.
 *
 * <p>This is the only class allowed to talk to the screen. It turns keystrokes
 * into calls on {@link LibraryService} and turns the objects (or exceptions)
 * that come back into readable output.
 *
 * <p>Error strategy used throughout:
 * <ul>
 *   <li><b>while typing a field</b> - a {@link ValidationException} is caught
 *       inside the prompt loop, so the user simply retypes that one field;</li>
 *   <li><b>when the service rejects the whole operation</b> (duplicate ISBN,
 *       unknown ISBN) - the message is printed and the user returns to the
 *       menu with the inventory untouched;</li>
 *   <li><b>end of input</b> - handled once in {@link #run()} so the program
 *       shuts down cleanly instead of crashing.</li>
 * </ul>
 */
public class LibraryMenu {

    // Menu option codes, named so the switch below reads like the menu itself.
    private static final int OPT_ADD = 1;
    private static final int OPT_LIST = 2;
    private static final int OPT_FIND = 3;
    private static final int OPT_SEARCH = 4;
    private static final int OPT_UPDATE = 5;
    private static final int OPT_DELETE = 6;
    private static final int OPT_EXIT = 7;

    /** Sentinel returned by the prompt helpers when the user cancels. */
    private static final String CANCELLED = null;

    private final LibraryService service;
    private final ConsoleInput input;
    private final PrintStream out;

    public LibraryMenu(LibraryService service, ConsoleInput input, PrintStream out) {
        this.service = service;
        this.input = input;
        this.out = out;
    }

    // ==================================================================
    // Main loop
    // ==================================================================

    /**
     * Runs the menu until the user chooses Exit or the input stream ends.
     *
     * <p>Flow: print banner -&gt; print menu -&gt; read a choice -&gt; dispatch
     * to a handler -&gt; repeat. Handlers never throw: they report their own
     * problems and return, which keeps this loop simple and the session alive.
     */
    public void run() {
        printBanner();
        boolean running = true;
        try {
            while (running) {
                printMenu();
                int choice = input.readIntInRange("Choose an option (1-7): ", OPT_ADD, OPT_EXIT);
                switch (choice) {
                    case OPT_ADD:
                        handleAdd();
                        break;
                    case OPT_LIST:
                        handleList();
                        break;
                    case OPT_FIND:
                        handleFind();
                        break;
                    case OPT_SEARCH:
                        handleSearch();
                        break;
                    case OPT_UPDATE:
                        handleUpdate();
                        break;
                    case OPT_DELETE:
                        handleDelete();
                        break;
                    case OPT_EXIT:
                        running = false;
                        break;
                    default:
                        // Unreachable: readIntInRange already restricts the range.
                        out.println("  ! Unknown option.");
                }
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

    private void printBanner() {
        out.println();
        out.println("===========================================");
        out.println("   LIBRARY BOOK INVENTORY  (in memory)");
        out.println("===========================================");
    }

    private void printMenu() {
        out.println();
        out.println("-------------------------------------------");
        out.println(" 1. Add a new book");
        out.println(" 2. List all books");
        out.println(" 3. Find a book by ISBN");
        out.println(" 4. Search by title or author");
        out.println(" 5. Update a book");
        out.println(" 6. Delete a book");
        out.println(" 7. Exit");
        out.println("-------------------------------------------");
        out.println(" Books on the shelf: " + service.count());
    }

    // ==================================================================
    // CREATE
    // ==================================================================

    /** Collects the four properties, then asks the service to store them. */
    private void handleAdd() {
        out.println();
        out.println("== Add a new book ==   (leave a field blank to cancel)");

        String isbn = promptIsbn("ISBN (10 or 13 digits, hyphens allowed): ");
        if (isbn == CANCELLED) {
            printCancelled();
            return;
        }
        String title = promptText("Title: ", "Title");
        if (title == CANCELLED) {
            printCancelled();
            return;
        }
        String author = promptText("Author: ", "Author");
        if (author == CANCELLED) {
            printCancelled();
            return;
        }
        Integer year = promptYear("Publication year: ");
        if (year == null) {
            printCancelled();
            return;
        }

        try {
            Book saved = service.addBook(isbn, title, author, year);
            out.println("  + Added: " + saved);
        } catch (DuplicateIsbnException e) {
            // Expected business rule: the shelf already holds this ISBN.
            out.println("  ! " + e.getMessage());
            out.println("    Use option 5 (Update) to change the existing record.");
        } catch (ValidationException e) {
            // Defensive: each field was already validated while it was typed.
            out.println("  ! " + e.getMessage());
        }
    }

    // ==================================================================
    // READ
    // ==================================================================

    /** Prints every book as a table. */
    private void handleList() {
        out.println();
        out.println("== All books ==");
        printTable(service.listAllBooks());
    }

    /** Looks up a single book by its primary key and shows its detail card. */
    private void handleFind() {
        out.println();
        out.println("== Find a book by ISBN ==   (leave blank to cancel)");

        String isbn = promptIsbn("ISBN: ");
        if (isbn == CANCELLED) {
            printCancelled();
            return;
        }
        try {
            printDetails(service.getByIsbn(isbn));
        } catch (BookNotFoundException | ValidationException e) {
            out.println("  ! " + e.getMessage());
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
            printTable(results);
        } catch (ValidationException e) {
            out.println("  ! " + e.getMessage());
        }
    }

    // ==================================================================
    // UPDATE
    // ==================================================================

    /**
     * Shows the current values, then offers each editable field with
     * "Enter = keep". A blank answer becomes {@code null}, which the service
     * reads as "do not change this field".
     */
    private void handleUpdate() {
        out.println();
        out.println("== Update a book ==   (leave the ISBN blank to cancel)");

        String isbn = promptIsbn("ISBN of the book to update: ");
        if (isbn == CANCELLED) {
            printCancelled();
            return;
        }

        Book current;
        try {
            current = service.getByIsbn(isbn);
        } catch (BookNotFoundException | ValidationException e) {
            out.println("  ! " + e.getMessage());
            return;
        }

        out.println("  Editing: " + current);
        out.println("  Press Enter to keep the value shown in brackets.");

        String newTitle = emptyToNull(input.readLine("  Title  [" + current.getTitle() + "]: "));
        String newAuthor = emptyToNull(input.readLine("  Author [" + current.getAuthor() + "]: "));
        String yearText = emptyToNull(input.readLine("  Year   [" + current.getPublicationYear() + "]: "));

        Integer newYear = null;
        if (yearText != null) {
            try {
                // Parse here so a bad year is reported before anything changes.
                newYear = InputValidator.requireYear(yearText);
            } catch (ValidationException e) {
                out.println("  ! " + e.getMessage() + " Nothing was changed.");
                return;
            }
        }

        if (newTitle == null && newAuthor == null && newYear == null) {
            out.println("  = No changes entered; the book was left as it is.");
            return;
        }

        try {
            Book updated = service.updateBook(isbn, newTitle, newAuthor, newYear);
            out.println("  * Updated: " + updated);
        } catch (BookNotFoundException | ValidationException e) {
            out.println("  ! " + e.getMessage() + " Nothing was changed.");
        }
    }

    // ==================================================================
    // DELETE
    // ==================================================================

    /** Shows the record first and asks for confirmation - deletion is final. */
    private void handleDelete() {
        out.println();
        out.println("== Delete a book ==   (leave blank to cancel)");

        String isbn = promptIsbn("ISBN of the book to delete: ");
        if (isbn == CANCELLED) {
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
            out.println("  ! " + e.getMessage());
        }
    }

    // ==================================================================
    // Prompt helpers - each one loops until the value is valid or cancelled
    // ==================================================================

    /**
     * Asks for an ISBN until a well-formed one is typed.
     *
     * @return the normalised ISBN, or {@link #CANCELLED} if the user pressed Enter
     */
    private String promptIsbn(String prompt) {
        while (true) {
            String raw = input.readLine(prompt);
            if (raw.isEmpty()) {
                return CANCELLED;
            }
            try {
                return InputValidator.requireIsbn(raw);
            } catch (ValidationException e) {
                out.println("  ! " + e.getMessage());
            }
        }
    }

    /**
     * Asks for a title/author until a usable value is typed.
     *
     * @return the trimmed text, or {@link #CANCELLED} if the user pressed Enter
     */
    private String promptText(String prompt, String fieldName) {
        while (true) {
            String raw = input.readLine(prompt);
            if (raw.isEmpty()) {
                return CANCELLED;
            }
            try {
                return InputValidator.requireText(raw, fieldName);
            } catch (ValidationException e) {
                out.println("  ! " + e.getMessage());
            }
        }
    }

    /**
     * Asks for a publication year until a plausible one is typed.
     *
     * @return the year, or {@code null} if the user pressed Enter
     */
    private Integer promptYear(String prompt) {
        while (true) {
            String raw = input.readLine(prompt);
            if (raw.isEmpty()) {
                return null;
            }
            try {
                return InputValidator.requireYear(raw);
            } catch (ValidationException e) {
                out.println("  ! " + e.getMessage());
            }
        }
    }

    // ==================================================================
    // Output helpers
    // ==================================================================

    /** Renders a list of books as an aligned table, or a friendly empty message. */
    private void printTable(List<Book> books) {
        if (books.isEmpty()) {
            out.println("  (no books to show)");
            return;
        }
        String rowFormat = "  %-3s %-15s %-34s %-24s %-6s%n";
        out.printf(rowFormat, "#", "ISBN", "TITLE", "AUTHOR", "YEAR");
        out.printf(rowFormat, "---", "---------------", "----------------------------------",
                "------------------------", "------");

        int index = 1;
        for (Book book : books) {
            out.printf(rowFormat,
                    index++,
                    book.getIsbn(),
                    fit(book.getTitle(), 34),
                    fit(book.getAuthor(), 24),
                    book.getPublicationYear());
        }
        out.println("  " + books.size() + " book(s) listed.");
    }

    /** Renders one book as a detail card. */
    private void printDetails(Book book) {
        out.println("  ISBN   : " + book.getIsbn());
        out.println("  Title  : " + book.getTitle());
        out.println("  Author : " + book.getAuthor());
        out.println("  Year   : " + book.getPublicationYear());
    }

    /** Shortens a value that would otherwise break the column alignment. */
    private String fit(String value, int width) {
        return value.length() <= width ? value : value.substring(0, width - 3) + "...";
    }

    /** Blank input means "no value given"; the rest of the code prefers null for that. */
    private String emptyToNull(String value) {
        return value.isEmpty() ? null : value;
    }

    private void printCancelled() {
        out.println("  = Cancelled; back to the menu.");
    }
}
