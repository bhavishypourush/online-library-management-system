package com.library.dao;

import com.library.config.DatabaseConfig;
import com.library.model.Book;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BookDao {

    public List<Book> findAll(String query, String category, String availability, boolean includeInactive, int limit, int offset) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT id, isbn, title, author, category, publisher, publish_year, shelf_location, total_copies, available_copies, is_active, created_at, updated_at "
              + "FROM books WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, query, category, availability, includeInactive);
        sql.append(" ORDER BY title ASC LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        List<Book> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public long countAll(String query, String category, String availability, boolean includeInactive) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM books WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, query, category, availability, includeInactive);
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    public List<String> findDistinctCategories() throws SQLException {
        String sql = "SELECT DISTINCT category FROM books WHERE is_active = TRUE ORDER BY category ASC";
        List<String> categories = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                categories.add(rs.getString(1));
            }
        }
        return categories;
    }

    public Optional<Book> findById(long id) throws SQLException {
        String sql = "SELECT id, isbn, title, author, category, publisher, publish_year, shelf_location, total_copies, available_copies, is_active, created_at, updated_at "
                   + "FROM books WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        }
        return Optional.empty();
    }

    public boolean existsByIsbnExcludingId(String isbn, long excludeId) throws SQLException {
        String sql = "SELECT 1 FROM books WHERE LOWER(isbn) = LOWER(?) AND id <> ? LIMIT 1";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, isbn);
            ps.setLong(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Book create(Book book) throws SQLException {
        String sql = "INSERT INTO books (isbn, title, author, category, publisher, publish_year, shelf_location, total_copies, available_copies, is_active) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE) RETURNING id, created_at, updated_at";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, book.getIsbn());
            ps.setString(2, book.getTitle());
            ps.setString(3, book.getAuthor());
            ps.setString(4, book.getCategory());
            ps.setString(5, book.getPublisher());
            if (book.getPublishYear() != null) ps.setInt(6, book.getPublishYear());
            else ps.setNull(6, Types.INTEGER);
            ps.setString(7, book.getShelfLocation());
            ps.setInt(8, book.getTotalCopies());
            ps.setInt(9, book.getAvailableCopies());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    book.setId(rs.getLong("id"));
                    Timestamp c = rs.getTimestamp("created_at");
                    Timestamp u = rs.getTimestamp("updated_at");
                    if (c != null) book.setCreatedAt(c.toInstant());
                    if (u != null) book.setUpdatedAt(u.toInstant());
                }
            }
        }
        return book;
    }

    public void update(Book book) throws SQLException {
        String sql = "UPDATE books SET isbn = ?, title = ?, author = ?, category = ?, publisher = ?, publish_year = ?, "
                   + "shelf_location = ?, total_copies = ?, available_copies = ?, is_active = ?, updated_at = NOW() WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, book.getIsbn());
            ps.setString(2, book.getTitle());
            ps.setString(3, book.getAuthor());
            ps.setString(4, book.getCategory());
            ps.setString(5, book.getPublisher());
            if (book.getPublishYear() != null) ps.setInt(6, book.getPublishYear());
            else ps.setNull(6, Types.INTEGER);
            ps.setString(7, book.getShelfLocation());
            ps.setInt(8, book.getTotalCopies());
            ps.setInt(9, book.getAvailableCopies());
            ps.setBoolean(10, book.isActive());
            ps.setLong(11, book.getId());
            ps.executeUpdate();
        }
    }

    public void deactivate(long id) throws SQLException {
        String sql = "UPDATE books SET is_active = FALSE, updated_at = NOW() WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    public boolean hasActiveBorrowings(long bookId) throws SQLException {
        String sql = "SELECT 1 FROM borrow_transactions WHERE book_id = ? AND status IN ('ISSUED', 'OVERDUE') LIMIT 1";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean hasAnyBorrowings(long bookId) throws SQLException {
        String sql = "SELECT 1 FROM borrow_transactions WHERE book_id = ? LIMIT 1";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void deleteHard(long id) throws SQLException {
        String sql = "DELETE FROM books WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    private void appendFilters(StringBuilder sql, List<Object> params, String query, String category, String availability, boolean includeInactive) {
        if (!includeInactive) {
            sql.append(" AND is_active = TRUE");
        }
        if (query != null && !query.isBlank()) {
            sql.append(" AND (LOWER(title) LIKE ? OR LOWER(author) LIKE ? OR LOWER(isbn) LIKE ? OR LOWER(category) LIKE ?)");
            String like = "%" + query.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category)) {
            sql.append(" AND LOWER(category) = LOWER(?)");
            params.add(category.trim());
        }
        if ("AVAILABLE".equalsIgnoreCase(availability)) {
            sql.append(" AND available_copies > 0");
        } else if ("UNAVAILABLE".equalsIgnoreCase(availability)) {
            sql.append(" AND available_copies = 0");
        }
    }

    private Book mapRow(ResultSet rs) throws SQLException {
        Book b = new Book();
        b.setId(rs.getLong("id"));
        b.setIsbn(rs.getString("isbn"));
        b.setTitle(rs.getString("title"));
        b.setAuthor(rs.getString("author"));
        b.setCategory(rs.getString("category"));
        b.setPublisher(rs.getString("publisher"));
        int year = rs.getInt("publish_year");
        b.setPublishYear(rs.wasNull() ? null : year);
        b.setShelfLocation(rs.getString("shelf_location"));
        b.setTotalCopies(rs.getInt("total_copies"));
        b.setAvailableCopies(rs.getInt("available_copies"));
        b.setActive(rs.getBoolean("is_active"));
        Timestamp c = rs.getTimestamp("created_at");
        Timestamp u = rs.getTimestamp("updated_at");
        if (c != null) b.setCreatedAt(c.toInstant());
        if (u != null) b.setUpdatedAt(u.toInstant());
        return b;
    }
}
