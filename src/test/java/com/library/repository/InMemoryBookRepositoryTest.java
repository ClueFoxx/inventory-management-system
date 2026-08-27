package com.library.repository;

import com.library.TestBooks;
import com.library.model.Book;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link InMemoryBookRepository}, the storage layer.
 *
 * <p>The repository is deliberately dumb: it stores and retrieves, and it is
 * the service above it that owns the business rules. These tests therefore
 * check storage behaviour only - keys, ordering, and what the repository hands
 * back to its callers.
 */
@DisplayName("InMemoryBookRepository")
class InMemoryBookRepositoryTest {

    private BookRepository repository;

    @BeforeEach
    void setUp() {
        // A fresh repository per test: no test may depend on another one.
        repository = new InMemoryBookRepository();
    }

    @Test
    @DisplayName("starts empty")
    void shouldStartEmpty() {
        assertEquals(0, repository.count());
        assertTrue(repository.findAll().isEmpty());
        assertFalse(repository.existsByIsbn(TestBooks.EFFECTIVE_JAVA_ISBN13));
    }

    @Test
    @DisplayName("saves a book and finds it again by ISBN")
    void shouldSaveAndFindBookByIsbn() {
        repository.save(TestBooks.effectiveJava());

        Optional<Book> found = repository.findByIsbn(TestBooks.EFFECTIVE_JAVA_ISBN13);

        assertTrue(found.isPresent());
        assertEquals("Effective Java", found.get().getTitle());
        assertEquals(1, repository.count());
        assertTrue(repository.existsByIsbn(TestBooks.EFFECTIVE_JAVA_ISBN13));
    }

    @Test
    @DisplayName("returns an empty Optional for an unknown ISBN instead of null")
    void shouldReturnEmptyOptionalForUnknownIsbn() {
        repository.save(TestBooks.effectiveJava());

        assertFalse(repository.findByIsbn(TestBooks.CLEAN_CODE_ISBN13).isPresent());
        assertDoesNotThrow(() -> repository.findByIsbn(null));
    }

    @Test
    @DisplayName("lists books in the order they were added")
    void shouldPreserveInsertionOrder() {
        repository.save(TestBooks.pragmaticProgrammer());
        repository.save(TestBooks.effectiveJava());
        repository.save(TestBooks.cleanCode());

        List<String> titles = repository.findAll().stream().map(Book::getTitle).toList();

        assertEquals(List.of("The Pragmatic Programmer", "Effective Java", "Clean Code"), titles);
    }

    @Test
    @DisplayName("refuses to overwrite an existing ISBN through save()")
    void shouldRejectDuplicateSave() {
        repository.save(TestBooks.effectiveJava());
        Book impostor = TestBooks.book(TestBooks.EFFECTIVE_JAVA_ISBN13, "Different Title", "Someone Else", 2020);

        assertThrows(IllegalStateException.class, () -> repository.save(impostor));

        // The original record must still be intact.
        assertEquals("Effective Java", repository.findByIsbn(TestBooks.EFFECTIVE_JAVA_ISBN13).get().getTitle());
        assertEquals(1, repository.count());
    }

    @Test
    @DisplayName("replaces the stored record on update()")
    void shouldReplaceBookOnUpdate() {
        repository.save(TestBooks.effectiveJava());
        Book edited = TestBooks.book(TestBooks.EFFECTIVE_JAVA_ISBN13, "Effective Java 3rd Ed.", "Joshua Bloch", 2018);

        assertTrue(repository.update(edited));
        assertEquals("Effective Java 3rd Ed.",
                repository.findByIsbn(TestBooks.EFFECTIVE_JAVA_ISBN13).get().getTitle());
        assertEquals(1, repository.count(), "update must not add a second record");
    }

    @Test
    @DisplayName("reports failure when updating a book that is not stored")
    void shouldReturnFalseWhenUpdatingUnknownBook() {
        assertFalse(repository.update(TestBooks.cleanCode()));
        assertEquals(0, repository.count());
    }

    @Test
    @DisplayName("deletes a book and returns the record that was removed")
    void shouldDeleteBookAndReturnIt() {
        repository.save(TestBooks.effectiveJava());
        repository.save(TestBooks.cleanCode());

        Optional<Book> removed = repository.deleteByIsbn(TestBooks.EFFECTIVE_JAVA_ISBN13);

        assertTrue(removed.isPresent());
        assertEquals("Effective Java", removed.get().getTitle());
        assertEquals(1, repository.count());
        assertFalse(repository.existsByIsbn(TestBooks.EFFECTIVE_JAVA_ISBN13));
    }

    @Test
    @DisplayName("deleting from an empty repository is harmless")
    void shouldReturnEmptyOptionalWhenDeletingFromEmptyRepository() {
        assertFalse(repository.deleteByIsbn(TestBooks.EFFECTIVE_JAVA_ISBN13).isPresent());
        assertEquals(0, repository.count());
    }

    @Test
    @DisplayName("hands back a list the caller is free to sort")
    void shouldReturnSortableList() {
        repository.save(TestBooks.pragmaticProgrammer());
        repository.save(TestBooks.cleanCode());

        List<Book> books = repository.findAll();

        // Callers routinely want a different order than insertion order; the
        // list handed out is a copy, so sorting it must not be a problem.
        assertDoesNotThrow(() -> books.sort(Comparator.comparing(Book::getTitle)));
        assertEquals("Clean Code", books.get(0).getTitle());
    }

    @Test
    @DisplayName("returns only the books that match the given test")
    void shouldReturnOnlyMatchingBooks() {
        repository.save(TestBooks.effectiveJava());
        repository.save(TestBooks.cleanCode());
        repository.save(TestBooks.pragmaticProgrammer());

        List<Book> matches = repository.findMatching(book -> book.getPublicationYear() < 2010);

        assertEquals(2, matches.size());
        assertEquals(List.of("Clean Code", "The Pragmatic Programmer"),
                matches.stream().map(Book::getTitle).toList(),
                "matches should keep insertion order");
    }

    @Test
    @DisplayName("returns copies from findMatching, never the stored records")
    void shouldReturnCopiesFromFindMatching() throws Exception {
        repository.save(TestBooks.cleanCode());

        List<Book> matches = repository.findMatching(book -> true);
        matches.get(0).setTitle("Edited Outside The Service");

        assertEquals("Clean Code", repository.findByIsbn(TestBooks.CLEAN_CODE_ISBN13).get().getTitle());
    }

    @Test
    @DisplayName("returns an empty list when nothing matches")
    void shouldReturnEmptyListWhenNothingMatches() {
        repository.save(TestBooks.effectiveJava());

        assertTrue(repository.findMatching(book -> false).isEmpty());
        assertTrue(new InMemoryBookRepository().findMatching(book -> true).isEmpty());
    }

    @Test
    @DisplayName("does not let a caller edit stored data through the list it returned")
    void shouldNotExposeStoredBooksForExternalMutation() throws Exception {
        repository.save(TestBooks.effectiveJava());

        Book fromRepository = repository.findAll().get(0);
        fromRepository.setTitle("Edited Outside The Service");

        assertEquals("Effective Java",
                repository.findByIsbn(TestBooks.EFFECTIVE_JAVA_ISBN13).get().getTitle(),
                "editing a book handed out by findAll() must not change the stored record");
    }

    @Test
    @DisplayName("does not let a caller edit stored data through findByIsbn()")
    void shouldNotExposeStoredBookThroughFindByIsbn() throws Exception {
        repository.save(TestBooks.cleanCode());

        repository.findByIsbn(TestBooks.CLEAN_CODE_ISBN13).get().setAuthor("Somebody Else");

        assertEquals("Robert C. Martin",
                repository.findByIsbn(TestBooks.CLEAN_CODE_ISBN13).get().getAuthor());
    }
}
