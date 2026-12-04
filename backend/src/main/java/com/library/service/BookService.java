package com.library.service;

import com.library.dao.BookDao;
import com.library.model.Book;
import com.library.util.AppException;
import com.library.util.ValidationUtil;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BookService {
    private final BookDao bookDao;

    public BookService() {
        this(new BookDao());
    }

    public BookService(BookDao bookDao) {
        this.bookDao = bookDao;
    }

    public Map<String, Object> listBooks(String query, String category, String availability, boolean includeInactive, int page, int size) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(100, Math.max(1, size));
        int offset = (safePage - 1) * safeSize;
        try {
            List<Book> items = bookDao.findAll(query, category, availability, includeInactive, safeSize, offset);
            long total = bookDao.countAll(query, category, availability, includeInactive);
            List<String> categories = bookDao.findDistinctCategories();

            Map<String, Object> res = new LinkedHashMap<>();
            res.put("items", items);
            res.put("total", total);
            res.put("page", safePage);
            res.put("size", safeSize);
            res.put("categories", categories);
            return res;
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to load books");
        }
    }

    public Book getBook(long id) {
        try {
            return bookDao.findById(id)
                    .orElseThrow(() -> new AppException(404, "Book not found"));
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to load book");
        }
    }

    public Book createBook(Book input) {
        validateBookInput(input);
        try {
            if (bookDao.existsByIsbnExcludingId(input.getIsbn(), 0L)) {
                throw new AppException(409, "A book with this ISBN already exists");
            }
            if (input.getAvailableCopies() > input.getTotalCopies()) {
                throw new AppException(400, "Available copies cannot exceed total copies");
            }
            return bookDao.create(input);
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to create book");
        }
    }

    public Book updateBook(long id, Book input) {
        validateBookInput(input);
        try {
            Book existing = bookDao.findById(id)
                    .orElseThrow(() -> new AppException(404, "Book not found"));

            if (bookDao.existsByIsbnExcludingId(input.getIsbn(), id)) {
                throw new AppException(409, "Another book with this ISBN already exists");
            }

            int currentlyIssued = existing.getTotalCopies() - existing.getAvailableCopies();
            if (input.getTotalCopies() < currentlyIssued) {
                throw new AppException(400, "Total copies cannot be less than currently issued copies (" + currentlyIssued + ")");
            }

            existing.setIsbn(input.getIsbn());
            existing.setTitle(input.getTitle());
            existing.setAuthor(input.getAuthor());
            existing.setCategory(input.getCategory());
            existing.setPublisher(input.getPublisher());
            existing.setPublishYear(input.getPublishYear());
            existing.setShelfLocation(input.getShelfLocation());
            existing.setTotalCopies(input.getTotalCopies());
            existing.setAvailableCopies(input.getTotalCopies() - currentlyIssued);
            existing.setActive(input.isActive());

            bookDao.update(existing);
            return existing;
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to update book");
        }
    }

    public String deleteOrDeactivateBook(long id) {
        try {
            bookDao.findById(id).orElseThrow(() -> new AppException(404, "Book not found"));
            if (bookDao.hasActiveBorrowings(id)) {
                throw new AppException(409, "Cannot delete or deactivate a book with active borrowings");
            }
            if (bookDao.hasAnyBorrowings(id)) {
                bookDao.deactivate(id);
                return "Book deactivated to preserve borrowing history";
            }
            bookDao.deleteHard(id);
            return "Book deleted permanently";
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to delete book");
        }
    }

    private void validateBookInput(Book b) {
        if (b == null) throw new AppException(400, "Book payload is required");
        b.setIsbn(ValidationUtil.requireNonBlank(b.getIsbn(), "ISBN"));
        b.setTitle(ValidationUtil.requireNonBlank(b.getTitle(), "Title"));
        b.setAuthor(ValidationUtil.requireNonBlank(b.getAuthor(), "Author"));
        b.setCategory(ValidationUtil.requireNonBlank(b.getCategory(), "Category"));
        if (b.getPublisher() != null) b.setPublisher(b.getPublisher().trim());
        if (b.getShelfLocation() != null) b.setShelfLocation(b.getShelfLocation().trim());
        if (b.getPublishYear() != null && (b.getPublishYear() < 1450 || b.getPublishYear() > 2100)) {
            throw new AppException(400, "Publish year must be between 1450 and 2100");
        }
        if (b.getTotalCopies() < 0 || b.getAvailableCopies() < 0) {
            throw new AppException(400, "Copy counts cannot be negative");
        }
    }
}
