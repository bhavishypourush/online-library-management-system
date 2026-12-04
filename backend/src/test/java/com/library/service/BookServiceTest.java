package com.library.service;

import com.library.dao.BookDao;
import com.library.model.Book;
import com.library.util.AppException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookServiceTest {
    private BookService bookService;
    private Map<Long, Book> store;
    private boolean activeBorrow;
    private boolean anyBorrow;

    @BeforeEach
    void setUp() {
        store = new HashMap<>();
        activeBorrow = false;
        anyBorrow = false;

        Book existing = new Book();
        existing.setId(1L);
        existing.setIsbn("978-0134685991");
        existing.setTitle("Effective Java");
        existing.setAuthor("Joshua Bloch");
        existing.setCategory("Computer Science");
        existing.setTotalCopies(5);
        existing.setAvailableCopies(5);
        existing.setActive(true);
        store.put(1L, existing);

        BookDao stubDao = new BookDao() {
            @Override
            public Optional<Book> findById(long id) {
                return Optional.ofNullable(store.get(id));
            }

            @Override
            public boolean existsByIsbnExcludingId(String isbn, long excludeId) {
                return store.values().stream().anyMatch(b -> b.getIsbn().equalsIgnoreCase(isbn) && b.getId() != excludeId);
            }

            @Override
            public Book create(Book book) {
                book.setId(2L);
                store.put(2L, book);
                return book;
            }

            @Override
            public boolean hasActiveBorrowings(long bookId) {
                return activeBorrow;
            }

            @Override
            public boolean hasAnyBorrowings(long bookId) {
                return anyBorrow;
            }

            @Override
            public void deactivate(long id) {
                store.get(id).setActive(false);
            }

            @Override
            public void deleteHard(long id) {
                store.remove(id);
            }
        };
        bookService = new BookService(stubDao);
    }

    @Test
    void createBookRejectsDuplicateIsbn() {
        Book dup = new Book();
        dup.setIsbn("978-0134685991");
        dup.setTitle("Another");
        dup.setAuthor("Author");
        dup.setCategory("CS");
        dup.setTotalCopies(2);
        dup.setAvailableCopies(2);

        AppException ex = assertThrows(AppException.class, () -> bookService.createBook(dup));
        assertEquals(409, ex.getStatusCode());
    }

    @Test
    void createBookRejectsAvailableExceedingTotal() {
        Book invalid = new Book();
        invalid.setIsbn("978-1111111111");
        invalid.setTitle("Test");
        invalid.setAuthor("Author");
        invalid.setCategory("CS");
        invalid.setTotalCopies(2);
        invalid.setAvailableCopies(3);

        AppException ex = assertThrows(AppException.class, () -> bookService.createBook(invalid));
        assertEquals(400, ex.getStatusCode());
    }

    @Test
    void deleteBlockedWhenActiveBorrowingExists() {
        activeBorrow = true;
        AppException ex = assertThrows(AppException.class, () -> bookService.deleteOrDeactivateBook(1L));
        assertEquals(409, ex.getStatusCode());
    }

    @Test
    void deleteDeactivatesWhenHistoricalBorrowingExists() {
        anyBorrow = true;
        String msg = bookService.deleteOrDeactivateBook(1L);
        assertTrue(msg.contains("deactivated"));
        assertFalse(store.get(1L).isActive());
    }

    @Test
    void deleteHardWhenNoBorrowingHistory() {
        String msg = bookService.deleteOrDeactivateBook(1L);
        assertTrue(msg.contains("deleted"));
        assertFalse(store.containsKey(1L));
    }
}
