package com.library;

import com.library.exception.DuplicateIsbnException;
import com.library.exception.ValidationException;
import com.library.repository.BookRepository;
import com.library.repository.InMemoryBookRepository;
import com.library.service.LibraryService;
import com.library.ui.ConsoleInput;
import com.library.ui.LibraryMenu;

/**
 * Entry point of the Library Book Inventory application.
 *
 * <p>The job of this class is deliberately small: read the command-line flags,
 * build the three objects the program is made of, connect them, and start the
 * menu. All of the actual behaviour lives in the layers below.
 *
 * <pre>
 *   InMemoryBookRepository   stores books in a LinkedHashMap
 *            |
 *   LibraryService           validates and applies the CRUD rules
 *            |
 *   LibraryMenu              prints menus, reads keystrokes, shows results
 * </pre>
 *
 * <p>Each layer receives the layer below through its constructor
 * (constructor injection), which is why the storage can be swapped without
 * touching the service, and the service can be tested without a console.
 *
 * <p>Usage, once the project has been packaged with {@code mvn clean package}:
 * <pre>
 *   java -jar inventory-management-system.jar           empty shelf
 *   java -jar inventory-management-system.jar --seed    three sample books
 *   java -jar inventory-management-system.jar --help    print the usage text
 * </pre>
 *
 * <p>The same flags work when the classes are run straight out of a build
 * directory, for example {@code java -cp target/classes com.library.Main}.
 */
public final class Main {

    private Main() {
        // no instances: this class only holds the entry point
    }

    public static void main(String[] args) {
        boolean seed = false;

        // ---- 1. read the command-line flags ----
        for (String arg : args) {
            switch (arg) {
                case "--seed":
                case "-s":
                    seed = true;
                    break;
                case "--help":
                case "-h":
                    printUsage();
                    return;                 // nothing else to do
                default:
                    System.out.println("Unknown option: " + arg);
                    printUsage();
                    return;
            }
        }

        // ---- 2. build and wire the layers ----
        BookRepository repository = new InMemoryBookRepository();
        LibraryService service = new LibraryService(repository);

        if (seed) {
            loadSampleBooks(service);
        }

        LibraryMenu menu = new LibraryMenu(service, new ConsoleInput(System.in, System.out), System.out);

        // ---- 3. hand control to the menu loop ----
        menu.run();
    }

    /**
     * Adds a few well-known books so a reviewer can try List / Update / Delete
     * without typing data first.
     *
     * <p>The ISBNs are real, so they also demonstrate that the check-digit
     * validation accepts genuine ISBN-13 and ISBN-10 numbers.
     */
    private static void loadSampleBooks(LibraryService service) {
        try {
            service.addBook("978-0-13-468599-1", "Effective Java", "Joshua Bloch", 2018);
            service.addBook("9780132350884", "Clean Code", "Robert C. Martin", 2008);
            service.addBook("020161622X", "The Pragmatic Programmer", "Andrew Hunt", 1999);
            System.out.println("Loaded " + service.count() + " sample book(s).");
        } catch (ValidationException | DuplicateIsbnException e) {
            // Sample data is a convenience, never a reason to stop the program.
            System.out.println("Could not load the sample data: " + e.getMessage());
        }
    }

    private static void printUsage() {
        System.out.println();
        System.out.println("Library Book Inventory - in-memory CRUD demo");
        System.out.println();
        // Both launch forms are shown because the application ships as a
        // runnable jar but is also started from a build directory during
        // development; printing only one of them misleads half the users.
        System.out.println("  java -jar inventory-management-system.jar [options]");
        System.out.println("  java -cp target/classes com.library.Main [options]");
        System.out.println();
        System.out.println("  -s, --seed   start with three sample books already on the shelf");
        System.out.println("  -h, --help   show this message");
        System.out.println();
    }
}
