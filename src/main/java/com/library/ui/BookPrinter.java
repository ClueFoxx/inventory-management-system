package com.library.ui;

import com.library.model.Book;

import java.io.PrintStream;
import java.util.List;

/**
 * Renders books for the console: the listing table and the single-book card.
 *
 * <p>This was carved out of {@link LibraryMenu}, which had grown to handle both
 * halves of the conversation - asking the user questions and formatting the
 * answers. Those change for different reasons (a new prompt has nothing to do
 * with a new column), so they are now separate classes. {@code LibraryMenu} is
 * left with the flow of the session, and column widths live in exactly one
 * place.
 */
class BookPrinter {

    private static final int INDEX_WIDTH = 3;
    private static final int ISBN_WIDTH = 15;
    private static final int TITLE_WIDTH = 34;
    private static final int AUTHOR_WIDTH = 24;
    private static final int YEAR_WIDTH = 6;

    /** Marks a value that had to be shortened to fit its column. */
    private static final String ELLIPSIS = "...";

    /**
     * Built from the width constants rather than written out as
     * {@code "  %-3s %-15s ..."}, so a column cannot be widened in one place
     * and left narrow in another.
     */
    private static final String ROW_FORMAT = "  %-" + INDEX_WIDTH + "s %-" + ISBN_WIDTH + "s %-"
            + TITLE_WIDTH + "s %-" + AUTHOR_WIDTH + "s %-" + YEAR_WIDTH + "s%n";

    private final PrintStream out;

    BookPrinter(PrintStream out) {
        this.out = out;
    }

    /** Prints the books as an aligned table, or a friendly note if there are none. */
    void printTable(List<Book> books) {
        if (books.isEmpty()) {
            out.println("  (no books to show)");
            return;
        }
        out.printf(ROW_FORMAT, "#", "ISBN", "TITLE", "AUTHOR", "YEAR");
        out.printf(ROW_FORMAT, dashes(INDEX_WIDTH), dashes(ISBN_WIDTH), dashes(TITLE_WIDTH),
                dashes(AUTHOR_WIDTH), dashes(YEAR_WIDTH));

        int index = 1;
        for (Book book : books) {
            out.printf(ROW_FORMAT,
                    index++,
                    book.getIsbn(),
                    fit(book.getTitle(), TITLE_WIDTH),
                    fit(book.getAuthor(), AUTHOR_WIDTH),
                    book.getPublicationYear());
        }
        out.println("  " + books.size() + " book(s) listed.");
    }

    /** Prints one book as a detail card. */
    void printDetails(Book book) {
        out.println("  ISBN   : " + book.getIsbn());
        out.println("  Title  : " + book.getTitle());
        out.println("  Author : " + book.getAuthor());
        out.println("  Year   : " + book.getPublicationYear());
    }

    /** Shortens a value that would otherwise break the column alignment. */
    private static String fit(String value, int width) {
        return value.length() <= width
                ? value
                : value.substring(0, width - ELLIPSIS.length()) + ELLIPSIS;
    }

    /** Builds the underline for a column of the given width. */
    private static String dashes(int width) {
        return "-".repeat(width);
    }
}
