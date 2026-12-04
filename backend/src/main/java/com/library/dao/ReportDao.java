package com.library.dao;

import com.library.config.DatabaseConfig;
import com.library.model.DashboardStats;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReportDao {

    public DashboardStats getDashboardStats() throws SQLException {
        DashboardStats stats = new DashboardStats();
        String bookSql = "SELECT COUNT(*) AS total_books, COALESCE(SUM(total_copies),0) AS total_copies, "
                       + "COALESCE(SUM(available_copies),0) AS available_copies FROM books WHERE is_active = TRUE";
        String memberSql = "SELECT COUNT(*) AS total_members, "
                         + "COUNT(*) FILTER (WHERE status = 'ACTIVE') AS active_members FROM users WHERE role = 'MEMBER'";
        String txSql = "SELECT "
                     + "COUNT(*) FILTER (WHERE status IN ('ISSUED', 'OVERDUE')) AS currently_issued, "
                     + "COUNT(*) FILTER (WHERE status = 'OVERDUE' OR (status = 'ISSUED' AND due_date < CURRENT_DATE)) AS overdue_tx, "
                     + "COALESCE(SUM(fine_amount), 0) AS total_fines "
                     + "FROM borrow_transactions";

        try (Connection conn = DatabaseConfig.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(bookSql); ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    stats.setTotalBooks(rs.getLong("total_books"));
                    stats.setTotalCopies(rs.getLong("total_copies"));
                    stats.setAvailableCopies(rs.getLong("available_copies"));
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(memberSql); ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    stats.setTotalMembers(rs.getLong("total_members"));
                    stats.setActiveMembers(rs.getLong("active_members"));
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(txSql); ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    stats.setCurrentlyIssued(rs.getLong("currently_issued"));
                    stats.setOverdueTransactions(rs.getLong("overdue_tx"));
                    stats.setTotalFines(rs.getBigDecimal("total_fines"));
                }
            }
        }
        if (stats.getTotalFines() == null) {
            stats.setTotalFines(BigDecimal.ZERO);
        }
        return stats;
    }

    public List<Map<String, Object>> getInventoryByCategory() throws SQLException {
        String sql = "SELECT category, COUNT(*) AS title_count, COALESCE(SUM(total_copies),0) AS total_copies, "
                   + "COALESCE(SUM(available_copies),0) AS available_copies, "
                   + "COALESCE(SUM(total_copies - available_copies),0) AS issued_copies "
                   + "FROM books WHERE is_active = TRUE GROUP BY category ORDER BY total_copies DESC";
        List<Map<String, Object>> rows = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("category", rs.getString("category"));
                row.put("titleCount", rs.getLong("title_count"));
                row.put("totalCopies", rs.getLong("total_copies"));
                row.put("availableCopies", rs.getLong("available_copies"));
                row.put("issuedCopies", rs.getLong("issued_copies"));
                rows.add(row);
            }
        }
        return rows;
    }

    public List<Map<String, Object>> getMostBorrowedBooks(int limit) throws SQLException {
        String sql = "SELECT b.id, b.isbn, b.title, b.author, b.category, COUNT(bt.id) AS borrow_count "
                   + "FROM books b LEFT JOIN borrow_transactions bt ON b.id = bt.book_id "
                   + "WHERE b.is_active = TRUE "
                   + "GROUP BY b.id, b.isbn, b.title, b.author, b.category "
                   + "ORDER BY borrow_count DESC, b.title ASC LIMIT ?";
        List<Map<String, Object>> rows = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("bookId", rs.getLong("id"));
                    row.put("isbn", rs.getString("isbn"));
                    row.put("title", rs.getString("title"));
                    row.put("author", rs.getString("author"));
                    row.put("category", rs.getString("category"));
                    row.put("borrowCount", rs.getLong("borrow_count"));
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    public List<Map<String, Object>> getTransactionsInPeriod(LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT bt.id, b.title AS book_title, b.isbn, m.full_name AS member_name, m.membership_code, "
                   + "bt.issue_date, bt.due_date, bt.return_date, bt.status, bt.fine_amount "
                   + "FROM borrow_transactions bt "
                   + "JOIN books b ON bt.book_id = b.id "
                   + "JOIN users m ON bt.member_id = m.id "
                   + "WHERE bt.issue_date >= ? AND bt.issue_date <= ? "
                   + "ORDER BY bt.issue_date DESC, bt.id DESC";
        List<Map<String, Object>> rows = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setDate(2, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", rs.getLong("id"));
                    row.put("bookTitle", rs.getString("book_title"));
                    row.put("isbn", rs.getString("isbn"));
                    row.put("memberName", rs.getString("member_name"));
                    row.put("membershipCode", rs.getString("membership_code"));
                    row.put("issueDate", rs.getDate("issue_date").toString());
                    row.put("dueDate", rs.getDate("due_date").toString());
                    Date ret = rs.getDate("return_date");
                    row.put("returnDate", ret != null ? ret.toString() : null);
                    row.put("status", rs.getString("status"));
                    row.put("fineAmount", rs.getBigDecimal("fine_amount"));
                    rows.add(row);
                }
            }
        }
        return rows;
    }
}
