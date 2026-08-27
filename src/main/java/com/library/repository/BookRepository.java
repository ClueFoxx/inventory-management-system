package com.library.repository;

import com.library.model.Book;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Storage contract for books - the boundary between "what we do with books"
 * (service layer) and "where books live" (this layer).
 *
 * <p>The whole application is written against this interface, so swapping the
 * in-memory map for a file or a database later means writing one new class and
 * changing one line in {@code Main} - nothing else.
 */
public interface BookRepository {

    /**
     * Stores a brand-new book.
     *
     * @throws IllegalStateException if the ISBN is already stored; the service
     *         layer checks first and raises a friendlier checked exception, so
     *         this is a programming-error guard, not a user-facing path
     */
    void save(Book book);

    /**
     * Re-stores a book that already exists (used after an edit).
     *
     * @return {@code true} if a record was replaced, {@code false} if the ISBN was unknown
     */
    boolean update(Book book);

    /**
     * Looks a book up by its primary key.
     *
     * @return an {@link Optional} that is empty when nothing matches - this is
     *         preferred over returning {@code null}, which callers forget to
     *         check. The book inside it is a detached copy: editing it does
     *         not change what is stored
     */
    Optional<Book> findByIsbn(String isbn);

    /**
     * @return every stored book, in the order the books were added, as a new
     *         modifiable list of detached copies - the caller is free to sort
     *         it or edit the books in it without affecting the inventory
     */
    List<Book> findAll();

    /**
     * Returns the stored books that satisfy {@code predicate}, in insertion
     * order, as detached copies.
     *
     * <p>This exists so that a filtered read does not have to copy the whole
     * inventory first: {@link #findAll()} copies every record, which is wasted
     * work when the caller is about to discard most of them. The rule being
     * applied stays with the caller, so the repository still holds no business
     * logic - it only decides what gets copied.
     *
     * <p>The predicate is applied to the stored records themselves rather than
     * to copies, so an implementation of it must only read the book it is
     * given, never modify it.
     *
     * @param predicate test applied to each stored book
     * @return a new modifiable list of copies of the matching books
     */
    List<Book> findMatching(Predicate<Book> predicate);

    /** @return {@code true} if a book with this ISBN is stored */
    boolean existsByIsbn(String isbn);

    /**
     * Removes a book.
     *
     * @return the removed book, or an empty {@link Optional} if the ISBN was unknown
     */
    Optional<Book> deleteByIsbn(String isbn);

    /** @return how many books are currently stored */
    int count();
}
