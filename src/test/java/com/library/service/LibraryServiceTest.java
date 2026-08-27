package com.library.service;

import com.library.TestBooks;
import com.library.exception.BookNotFoundException;
import com.library.exception.DuplicateIsbnException;
import com.library.exception.ValidationException;
import com.library.model.Book;
import com.library.repository.BookRepository;
import com.library.repository.InMemoryBookRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link LibraryService}, the layer that owns the CRUD rules.
 *
 * <p>Each test starts from a fresh service on top of a fresh repository, so the
 * service is tested through its public API exactly as the console uses it.
 */
@DisplayName("LibraryService")
class LibraryServiceTest {

    private BookRepository repository;
    private LibraryService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryBookRepository();
        service = new LibraryService(repository);
    }

    // ------------------------------------------------------------------
    // CREATE
    // ------------------------------------------------------------------

    @Test
    @DisplayName("adds a book and puts it on the shelf")
    void shouldAddBookSuccessfully() throws Exception {
        Book added = service.addBook(TestBooks.EFFECTIVE_JAVA_ISBN13, "Effective Java", "Joshua Bloch", 2018);

        assertNotNull(added);
        assertEquals(TestBooks.EFFECTIVE_JAVA_ISBN13, added.getIsbn());
        assertEquals(1, service.count());
        assertTrue(repository.existsByIsbn(TestBooks.EFFECTIVE_JAVA_ISBN13));
    }

    @Test
    @DisplayName("rejects a second book with the same ISBN")
    void shouldRejectDuplicateIsbn() throws Exception {
        service.addBook(TestBooks.EFFECTIVE_JAVA_ISBN13, "Effective Java", "Joshua Bloch", 2018);

        DuplicateIsbnException thrown = assertThrows(DuplicateIsbnException.class,
                () -> service.addBook(TestBooks.EFFECTIVE_JAVA_ISBN13, "Impostor", "Nobody", 2020));

        assertEquals(TestBooks.EFFECTIVE_JAVA_ISBN13, thrown.getIsbn());
        assertEquals(1, service.count(), "the rejected book must not be stored");
        assertEquals("Effective Java", service.getByIsbn(TestBooks.EFFECTIVE_JAVA_ISBN13).getTitle());
    }

    @Test
    @DisplayName("recognises a duplicate even when the ISBN is typed differently")
    void shouldRejectDuplicateIsbnWrittenWithHyphens() throws Exception {
        service.addBook(TestBooks.EFFECTIVE_JAVA_ISBN13, "Effective Java", "Joshua Bloch", 2018);

        assertThrows(DuplicateIsbnException.class,
                () -> service.addBook("978-0-13-468599-1", "Effective Java", "Joshua Bloch", 2018));
        assertEquals(1, service.count());
    }

    @Test
    @DisplayName("refuses to add a book with invalid data")
    void shouldRejectInvalidBookData() {
        assertThrows(ValidationException.class,
                () -> service.addBook(TestBooks.BAD_CHECKSUM_ISBN13, "Some Title", "Some Author", 2020));
        assertThrows(ValidationException.class,
                () -> service.addBook(TestBooks.CLEAN_CODE_ISBN13, "  ", "Some Author", 2020));
        assertThrows(ValidationException.class,
                () -> service.addBook(TestBooks.CLEAN_CODE_ISBN13, "Clean Code", "Robert C. Martin", 1000));

        assertEquals(0, service.count(), "nothing may be stored when validation fails");
    }

    @Test
    @DisplayName("cannot be built without a repository")
    void shouldRejectNullRepository() {
        assertThrows(IllegalArgumentException.class, () -> new LibraryService(null));
    }

    // ------------------------------------------------------------------
    // READ
    // ------------------------------------------------------------------

    @Test
    @DisplayName("lists books in the order they were added")
    void shouldListBooksInInsertionOrder() throws Exception {
        addThreeBooks();

        List<String> titles = service.listAllBooks().stream().map(Book::getTitle).toList();

        assertEquals(List.of("Effective Java", "Clean Code", "The Pragmatic Programmer"), titles);
        assertEquals(3, service.count());
    }

    @Test
    @DisplayName("returns an empty list when nothing has been added")
    void shouldReturnEmptyListWhenShelfIsEmpty() {
        assertTrue(service.listAllBooks().isEmpty());
        assertEquals(0, service.count());
    }

    @Test
    @DisplayName("finds a book whether or not the ISBN is formatted")
    void shouldFindBookByIsbn() throws Exception {
        service.addBook(TestBooks.EFFECTIVE_JAVA_ISBN13, "Effective Java", "Joshua Bloch", 2018);

        assertEquals("Effective Java", service.getByIsbn(TestBooks.EFFECTIVE_JAVA_ISBN13).getTitle());
        assertEquals("Effective Java", service.getByIsbn("978-0-13-468599-1").getTitle());
    }

    @Test
    @DisplayName("throws BookNotFoundException for an ISBN that is not on the shelf")
    void shouldThrowBookNotFoundException() throws Exception {
        service.addBook(TestBooks.EFFECTIVE_JAVA_ISBN13, "Effective Java", "Joshua Bloch", 2018);

        BookNotFoundException thrown = assertThrows(BookNotFoundException.class,
                () -> service.getByIsbn(TestBooks.CLEAN_CODE_ISBN13));

        assertEquals(TestBooks.CLEAN_CODE_ISBN13, thrown.getIsbn());
    }

    @Test
    @DisplayName("searches title and author without caring about capitals")
    void shouldSearchByTitleAndAuthorCaseInsensitively() throws Exception {
        addThreeBooks();

        assertEquals(1, service.search("CLEAN").size());
        assertEquals(1, service.search("clean code").size());
        assertEquals(1, service.search("bloch").size());
        assertEquals(1, service.search("  Hunt  ").size(), "a padded keyword should still match");
    }

    @Test
    @DisplayName("returns every match sorted by title")
    void shouldReturnSearchResultsSortedByTitle() throws Exception {
        addThreeBooks();

        List<String> titles = service.search("a").stream().map(Book::getTitle).toList();

        assertTrue(titles.size() > 1, "the keyword should match several books");
        List<String> sorted = titles.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
        assertEquals(sorted, titles);
    }

    @Test
    @DisplayName("returns an empty list when nothing matches, or when the shelf is empty")
    void shouldReturnEmptyListWhenSearchFindsNothing() throws Exception {
        assertTrue(service.search("anything").isEmpty(), "searching an empty shelf must not fail");

        addThreeBooks();
        assertTrue(service.search("Kotlin In Action").isEmpty());
    }

    @Test
    @DisplayName("rejects a blank search keyword")
    void shouldRejectBlankSearchKeyword() {
        assertThrows(ValidationException.class, () -> service.search(""));
        assertThrows(ValidationException.class, () -> service.search("   "));
        assertThrows(ValidationException.class, () -> service.search(null));
    }

    // ------------------------------------------------------------------
    // UPDATE
    // ------------------------------------------------------------------

    @Test
    @DisplayName("updates the fields that were supplied")
    void shouldUpdateBookSuccessfully() throws Exception {
        service.addBook(TestBooks.PRAGMATIC_ISBN10, "The Pragmatic Programmer", "Andrew Hunt", 1999);

        Book updated = service.updateBook(TestBooks.PRAGMATIC_ISBN10,
                "The Pragmatic Programmer, 20th Anniversary Edition", "Hunt and Thomas", 2019);

        assertEquals("The Pragmatic Programmer, 20th Anniversary Edition", updated.getTitle());
        assertEquals("Hunt and Thomas", updated.getAuthor());
        assertEquals(2019, updated.getPublicationYear());

        // The change must be visible through a fresh read, not just on the
        // object the method returned.
        Book reloaded = service.getByIsbn(TestBooks.PRAGMATIC_ISBN10);
        assertEquals("Hunt and Thomas", reloaded.getAuthor());
        assertEquals(1, service.count());
    }

    @Test
    @DisplayName("keeps a field when null is passed for it")
    void shouldKeepFieldsThatAreNotSupplied() throws Exception {
        service.addBook(TestBooks.CLEAN_CODE_ISBN13, "Clean Code", "Robert C. Martin", 2008);

        Book updated = service.updateBook(TestBooks.CLEAN_CODE_ISBN13, null, "Uncle Bob", null);

        assertEquals("Clean Code", updated.getTitle());
        assertEquals("Uncle Bob", updated.getAuthor());
        assertEquals(2008, updated.getPublicationYear());
    }

    @Test
    @DisplayName("throws BookNotFoundException when updating an unknown ISBN")
    void shouldThrowWhenUpdatingUnknownBook() {
        assertThrows(BookNotFoundException.class,
                () -> service.updateBook(TestBooks.CLEAN_CODE_ISBN13, "New Title", null, null));
    }

    @Test
    @DisplayName("leaves the book untouched when one of the new values is invalid")
    void shouldNotPartiallyUpdateBookWhenValidationFails() throws Exception {
        service.addBook(TestBooks.CLEAN_CODE_ISBN13, "Clean Code", "Robert C. Martin", 2008);

        // The title and the author are fine; the year is not. Nothing at all
        // may be written, otherwise the record is left half-edited.
        assertThrows(ValidationException.class, () -> service.updateBook(
                TestBooks.CLEAN_CODE_ISBN13, "A Perfectly Good Title", "A Perfectly Good Author", 1000));

        Book unchanged = service.getByIsbn(TestBooks.CLEAN_CODE_ISBN13);
        assertEquals("Clean Code", unchanged.getTitle());
        assertEquals("Robert C. Martin", unchanged.getAuthor());
        assertEquals(2008, unchanged.getPublicationYear());
    }

    @Test
    @DisplayName("rejects an invalid new title without changing the record")
    void shouldRejectInvalidTitleOnUpdate() throws Exception {
        service.addBook(TestBooks.CLEAN_CODE_ISBN13, "Clean Code", "Robert C. Martin", 2008);

        assertThrows(ValidationException.class,
                () -> service.updateBook(TestBooks.CLEAN_CODE_ISBN13, "   ", null, null));

        assertEquals("Clean Code", service.getByIsbn(TestBooks.CLEAN_CODE_ISBN13).getTitle());
    }

    // ------------------------------------------------------------------
    // DELETE
    // ------------------------------------------------------------------

    @Test
    @DisplayName("deletes a book and returns the removed record")
    void shouldDeleteExistingBook() throws Exception {
        addThreeBooks();

        Book removed = service.deleteBook("978-0-13-235-0884");

        assertEquals("Clean Code", removed.getTitle());
        assertEquals(2, service.count());
        assertThrows(BookNotFoundException.class, () -> service.getByIsbn(TestBooks.CLEAN_CODE_ISBN13));
    }

    @Test
    @DisplayName("throws BookNotFoundException when deleting an unknown ISBN")
    void shouldThrowWhenDeletingUnknownBook() throws Exception {
        service.addBook(TestBooks.EFFECTIVE_JAVA_ISBN13, "Effective Java", "Joshua Bloch", 2018);

        assertThrows(BookNotFoundException.class, () -> service.deleteBook(TestBooks.CLEAN_CODE_ISBN13));
        assertThrows(BookNotFoundException.class, () -> service.deleteBook(TestBooks.PRAGMATIC_ISBN10));
        assertEquals(1, service.count(), "a failed delete must not remove anything");
    }

    @Test
    @DisplayName("rejects a malformed ISBN on delete instead of silently doing nothing")
    void shouldRejectMalformedIsbnOnDelete() {
        assertThrows(ValidationException.class, () -> service.deleteBook("not-an-isbn"));
        assertThrows(ValidationException.class, () -> service.deleteBook(null));
    }

    @Test
    @DisplayName("empties the shelf when every book is deleted")
    void shouldEmptyShelfWhenAllBooksAreDeleted() throws Exception {
        addThreeBooks();

        service.deleteBook(TestBooks.EFFECTIVE_JAVA_ISBN13);
        service.deleteBook(TestBooks.CLEAN_CODE_ISBN13);
        service.deleteBook(TestBooks.PRAGMATIC_ISBN10);

        assertEquals(0, service.count());
        assertTrue(service.listAllBooks().isEmpty());
        assertFalse(repository.existsByIsbn(TestBooks.EFFECTIVE_JAVA_ISBN13));
    }

    // ------------------------------------------------------------------
    // Regression tests for the bugs found in Week 3
    // ------------------------------------------------------------------

    @Test
    @DisplayName("BUG-01: hands back a listing the caller can sort")
    void shouldReturnListingThatTheCallerCanSort() throws Exception {
        addThreeBooks();

        List<Book> listing = service.listAllBooks();
        listing.sort(Comparator.comparing(Book::getPublicationYear));

        assertEquals(1999, listing.get(0).getPublicationYear());
        assertEquals(2018, listing.get(2).getPublicationYear());
    }

    @Test
    @DisplayName("BUG-02: editing a book from the listing does not change the shelf")
    void shouldNotLetCallerEditTheShelfThroughTheListing() throws Exception {
        addThreeBooks();

        service.listAllBooks().get(0).setTitle("Edited Behind The Service");

        assertEquals("Effective Java", service.getByIsbn(TestBooks.EFFECTIVE_JAVA_ISBN13).getTitle());
    }

    /** Puts the same three books on the shelf for the tests that need data. */
    private void addThreeBooks() throws Exception {
        service.addBook(TestBooks.EFFECTIVE_JAVA_ISBN13, "Effective Java", "Joshua Bloch", 2018);
        service.addBook(TestBooks.CLEAN_CODE_ISBN13, "Clean Code", "Robert C. Martin", 2008);
        service.addBook(TestBooks.PRAGMATIC_ISBN10, "The Pragmatic Programmer", "Andrew Hunt", 1999);
    }
}
