package com.library.repository;

import com.library.model.Book;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
        booksByIsbn.put(book.getIsbn(), book);
    }

    @Override
    public boolean update(Book book) {
        if (!booksByIsbn.containsKey(book.getIsbn())) {
            return false;
        }
        // Re-putting the entry keeps this method meaningful for future
        // implementations (a database version would run an UPDATE here).
        booksByIsbn.put(book.getIsbn(), book);
        return true;
    }

    @Override
    public Optional<Book> findByIsbn(String isbn) {
        // Optional.ofNullable turns "key missing" into an empty Optional.
        return Optional.ofNullable(booksByIsbn.get(isbn));
    }

    @Override
    public List<Book> findAll() {
        // A copy wrapped as unmodifiable: callers can read and sort their own
        // copy, but they cannot reach in and corrupt the repository's state.
        return Collections.unmodifiableList(new ArrayList<>(booksByIsbn.values()));
    }

    @Override
    public boolean existsByIsbn(String isbn) {
        return booksByIsbn.containsKey(isbn);
    }

    @Override
    public Optional<Book> deleteByIsbn(String isbn) {
        // Map.remove conveniently returns the previous value (or null).
        return Optional.ofNullable(booksByIsbn.remove(isbn));
    }

    @Override
    public int count() {
        return booksByIsbn.size();
    }
}
