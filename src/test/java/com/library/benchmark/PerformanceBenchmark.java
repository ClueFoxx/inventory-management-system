package com.library.benchmark;

import com.library.repository.InMemoryBookRepository;
import com.library.service.LibraryService;
import com.library.util.InputValidator;

import java.util.ArrayList;
import java.util.List;

/**
 * A small stopwatch benchmark for the operations that Week 4 touched.
 *
 * <p>This is deliberately <em>not</em> a JUnit test. Timings depend on the
 * machine and on what else it is doing, so a threshold assertion would fail at
 * random and teach the team to ignore the build. It is a {@code main} method
 * that is run by hand when a number is wanted:
 *
 * <pre>
 *   mvn test-compile
 *   java -cp target/classes;target/test-classes com.library.benchmark.PerformanceBenchmark
 * </pre>
 *
 * <p>Method: each measurement is run {@value #WARMUP_ROUNDS} times to let the
 * JIT compile the hot paths, then {@value #MEASURED_ROUNDS} more times, and the
 * <em>fastest</em> of those is reported. Taking the best run rather than the
 * average removes most of the noise from garbage collection and from other
 * processes, at the cost of flattering every version equally.
 *
 * <p>Treat the results as an order-of-magnitude guide, not as a precise figure.
 */
public final class PerformanceBenchmark {

    private static final int BOOK_COUNT = 5_000;
    private static final int WARMUP_ROUNDS = 5;
    private static final int MEASURED_ROUNDS = 7;

    private static final int ISBN_VALIDATIONS = 200_000;
    private static final int SEARCH_REPEATS = 200;
    private static final int LISTING_REPEATS = 200;
    private static final int CRUD_CYCLES = 20_000;

    /** Keeps results reachable so the JIT cannot delete the work being measured. */
    private static long blackhole;

    private PerformanceBenchmark() {
        // entry point only
    }

    public static void main(String[] args) throws Exception {
        List<String> isbns = buildIsbns(BOOK_COUNT);
        LibraryService service = buildStockedService(isbns);

        System.out.println("Library Inventory - performance benchmark");
        System.out.println("Books in the inventory: " + service.count());
        System.out.println("Java: " + System.getProperty("java.version")
                + "  OS: " + System.getProperty("os.name"));
        System.out.println();
        System.out.printf("%-42s %12s %14s%n", "Operation", "best (ms)", "per op");
        System.out.println("-".repeat(70));

        // 1. ISBN validation and normalisation, the hottest small method.
        report("ISBN validate+normalise x" + ISBN_VALIDATIONS, ISBN_VALIDATIONS, () -> {
            for (int i = 0; i < ISBN_VALIDATIONS; i++) {
                blackhole += InputValidator.requireIsbn("978-0-13-468599-1").length();
            }
        });

        // 2. Search: one keyword that matches almost nothing, one that matches
        //    many. Both scan the whole inventory; they differ in how many
        //    results have to be built.
        report("search, rare keyword x" + SEARCH_REPEATS, SEARCH_REPEATS, () -> {
            for (int i = 0; i < SEARCH_REPEATS; i++) {
                blackhole += service.search("Volume 4321").size();
            }
        });
        report("search, common keyword x" + SEARCH_REPEATS, SEARCH_REPEATS, () -> {
            for (int i = 0; i < SEARCH_REPEATS; i++) {
                blackhole += service.search("Author 7").size();
            }
        });

        // 3. Listing: a control. Every book must be copied in both versions,
        //    so this one is expected NOT to improve.
        report("list all books x" + LISTING_REPEATS, LISTING_REPEATS, () -> {
            for (int i = 0; i < LISTING_REPEATS; i++) {
                blackhole += service.listAllBooks().size();
            }
        });

        // 4. A full add -> find -> update -> delete cycle.
        report("CRUD cycle x" + CRUD_CYCLES, CRUD_CYCLES, () -> {
            for (int i = 0; i < CRUD_CYCLES; i++) {
                String isbn = isbn13(900_000_000 + (i % 1000));
                service.addBook(isbn, "Temporary Title", "Temporary Author", 2020);
                blackhole += service.getByIsbn(isbn).getPublicationYear();
                service.updateBook(isbn, "Edited Title", null, null);
                blackhole += service.deleteBook(isbn).getTitle().length();
            }
        });

        System.out.println("-".repeat(70));
        System.out.println("(checksum " + blackhole + " - printed only so the work cannot be optimised away)");
    }

    /** Runs the work, warm-up first, and prints the fastest measured round. */
    private static void report(String name, int operations, Work work) throws Exception {
        for (int i = 0; i < WARMUP_ROUNDS; i++) {
            work.run();
        }
        long bestNanos = Long.MAX_VALUE;
        for (int i = 0; i < MEASURED_ROUNDS; i++) {
            long start = System.nanoTime();
            work.run();
            bestNanos = Math.min(bestNanos, System.nanoTime() - start);
        }
        double millis = bestNanos / 1_000_000.0;
        double perOpMicros = bestNanos / 1_000.0 / operations;
        System.out.printf("%-42s %12.2f %11.3f us%n", name, millis, perOpMicros);
    }

    /** Builds an inventory whose titles and authors give search realistic work. */
    private static LibraryService buildStockedService(List<String> isbns) throws Exception {
        LibraryService service = new LibraryService(new InMemoryBookRepository());
        for (int i = 0; i < isbns.size(); i++) {
            service.addBook(isbns.get(i),
                    "Java Programming Volume " + i,
                    "Author " + (i % 500),
                    1990 + (i % 30));
        }
        return service;
    }

    private static List<String> buildIsbns(int count) {
        List<String> isbns = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            isbns.add(isbn13(i));
        }
        return isbns;
    }

    /**
     * Builds a genuinely valid ISBN-13 for the given index, so the benchmark
     * exercises the same validation path a real book would.
     */
    private static String isbn13(int index) {
        String prefix = String.format("978%09d", index);
        int sum = 0;
        for (int i = 0; i < prefix.length(); i++) {
            int digit = prefix.charAt(i) - '0';
            sum += (i % 2 == 0) ? digit : digit * 3;
        }
        return prefix + ((10 - (sum % 10)) % 10);
    }

    /** A block of work that is allowed to throw, unlike {@link Runnable}. */
    @FunctionalInterface
    private interface Work {
        void run() throws Exception;
    }
}
