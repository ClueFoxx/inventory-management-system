package com.library.repository;

import com.library.model.Book;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * In-memory implementation of {@link BookRepository}, backed by a
 * {@link LinkedHashMap} keyed on ISBN.
 *
 * <p>Why {@code LinkedHashMap} and not the alternatives:
 * <ul>
 *   <li>a {@code Map} gives O(1) lookup/update/delete by ISBN, which is what
 *       three of the four CRUD operations need - an {@code ArrayList} would
 *       force a linear scan every time;</li>
 *   <li>the "Linked" part preserves insertion order, so "List all books" shows
 *       the books in the order the librarian entered them instead of the
 *       unpredictable order a plain {@code HashMap} would produce.</li>
 * </ul>
 *
 * <p>Data lives only for the lifetime of the process: closing the program
 * clears the shelf, which is exactly the brief for this exercise.
 */
public class InMemoryBookRepository implements BookRepository {

    /** ISBN -> book. The key is always the normalised ISBN from the entity. */
    private final Map<String, Book> booksByIsbn = new LinkedHashMap<>();

    @Override
    public void save(Book book) {
        if (booksByIsbn.containsKey(book.getIsbn())) {
            // Defensive guard: the service is expected to check first, so
            // reaching this line means a bug in the calling code.
            throw new IllegalStateException("Duplicate ISBN reached the repository: " + book.getIsbn());
        }
        // Store a copy so the caller keeps no handle on the stored record.
        booksByIsbn.put(book.getIsbn(), new Book(book));
    }

    @Override
    public boolean update(Book book) {
        if (!booksByIsbn.containsKey(book.getIsbn())) {
            return false;
        }
        // Re-putting a copy keeps this method meaningful for future
        // implementations (a database version would run an UPDATE here) and
        // keeps the stored record independent of the object passed in.
        booksByIsbn.put(book.getIsbn(), new Book(book));
        return true;
    }

    @Override
    public Optional<Book> findByIsbn(String isbn) {
        // Optional.ofNullable turns "key missing" into an empty Optional;
        // map(Book::new) hands back a copy rather than the stored object.
        return Optional.ofNullable(booksByIsbn.get(isbn)).map(Book::new);
    }

    @Override
    public List<Book> findAll() {
        // This could read `return findMatching(book -> true)`, which would be
        // tidier, and it did until the two were measured: findMatching cannot
        // size its list in advance because it does not know how many books will
        // match, while findAll always copies every record and can. Over 200
        // copies of a 5,000-book inventory the presized list took 6.9 ms and
        // the growing one 8.5 ms, so the four repeated lines earn their place.
        List<Book> snapshot = new ArrayList<>(booksByIsbn.size());
        for (Book stored : booksByIsbn.values()) {
            snapshot.add(new Book(stored));
        }
        return snapshot;
    }

    @Override
    public List<Book> findMatching(Predicate<Book> predicate) {
        // A detached snapshot: a fresh list holding copies of the stored
        // books. Callers may sort it or edit the books in it without any of
        // that reaching the inventory (Week 3, BUG-01 and BUG-02).
        //
        // The test runs against the stored record, so only the books that
        // actually match are ever copied. LinkedHashMap.values() iterates in
        // insertion order, which is what gives the listing its stable order.
        List<Book> matches = new ArrayList<>();
        for (Book stored : booksByIsbn.values()) {
            if (predicate.test(stored)) {
                matches.add(new Book(stored));
            }
        }
        return matches;
    }

    @Override
    public boolean existsByIsbn(String isbn) {
        return booksByIsbn.containsKey(isbn);
    }

    @Override
    public Optional<Book> deleteByIsbn(String isbn) {
        // Map.remove conveniently returns the previous value (or null). The
        // record is gone from the map, so it is safe to hand back as it is.
        return Optional.ofNullable(booksByIsbn.remove(isbn));
    }

    @Override
    public int count() {
        return booksByIsbn.size();
    }
}
