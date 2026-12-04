package com.library.dao;

import com.library.config.DatabaseConfig;
import com.library.model.BorrowTransaction;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TransactionDao {

    public List<BorrowTransaction> findAll(String query, String status, Long memberId, int limit, int offset) throws SQLException {
        StringBuilder sql = new StringBuilder(baseSelect() + " WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, query, status, memberId);
        sql.append(" ORDER BY bt.created_at DESC LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        List<BorrowTransaction> list = new ArrayList<>();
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

    public long countAll(String query, String status, Long memberId) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM borrow_transactions bt "
              + "JOIN books b ON bt.book_id = b.id "
              + "JOIN users m ON bt.member_id = m.id WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, query, status, memberId);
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

    public Optional<BorrowTransaction> findById(long id) throws SQLException {
        String sql = baseSelect() + " WHERE bt.id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        }
        return Optional.empty();
    }

    public int countActiveByMember(Connection conn, long memberId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM borrow_transactions WHERE member_id = ? AND status IN ('ISSUED', 'OVERDUE')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public boolean hasActiveBookForMember(Connection conn, long memberId, long bookId) throws SQLException {
        String sql = "SELECT 1 FROM borrow_transactions WHERE member_id = ? AND book_id = ? AND status IN ('ISSUED', 'OVERDUE') LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            ps.setLong(2, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public long insertIssue(Connection conn, long bookId, long memberId, long issuedBy,
                            LocalDate issueDate, LocalDate dueDate, String remarks) throws SQLException {
        String sql = "INSERT INTO borrow_transactions (book_id, member_id, issued_by, issue_date, due_date, status, fine_amount, remarks) "
                   + "VALUES (?, ?, ?, ?, ?, 'ISSUED', 0.00, ?) RETURNING id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, bookId);
            ps.setLong(2, memberId);
            ps.setLong(3, issuedBy);
            ps.setDate(4, Date.valueOf(issueDate));
            ps.setDate(5, Date.valueOf(dueDate));
            ps.setString(6, remarks);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        throw new SQLException("Failed to insert borrow transaction");
    }

    public void markReturned(Connection conn, long txId, LocalDate returnDate, BigDecimal fineAmount, String remarks) throws SQLException {
        String sql = "UPDATE borrow_transactions SET return_date = ?, status = 'RETURNED', fine_amount = ?, "
                   + "remarks = COALESCE(?, remarks), updated_at = NOW() WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(returnDate));
            ps.setBigDecimal(2, fineAmount);
            ps.setString(3, remarks);
            ps.setLong(4, txId);
            ps.executeUpdate();
        }
    }

    private String baseSelect() {
        return "SELECT bt.id, bt.book_id, b.title AS book_title, b.isbn AS book_isbn, "
             + "bt.member_id, m.full_name AS member_name, m.email AS member_email, m.membership_code, "
             + "bt.issued_by, a.full_name AS issued_by_name, "
             + "bt.issue_date, bt.due_date, bt.return_date, bt.status, bt.fine_amount, bt.remarks, "
             + "bt.created_at, bt.updated_at "
             + "FROM borrow_transactions bt "
             + "JOIN books b ON bt.book_id = b.id "
             + "JOIN users m ON bt.member_id = m.id "
             + "JOIN users a ON bt.issued_by = a.id";
    }

    private void appendFilters(StringBuilder sql, List<Object> params, String query, String status, Long memberId) {
        if (memberId != null) {
            sql.append(" AND bt.member_id = ?");
            params.add(memberId);
        }
        if (query != null && !query.isBlank()) {
            sql.append(" AND (LOWER(b.title) LIKE ? OR LOWER(b.isbn) LIKE ? OR LOWER(m.full_name) LIKE ? OR LOWER(COALESCE(m.membership_code, '')) LIKE ?)");
            String like = "%" + query.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            if ("OVERDUE".equalsIgnoreCase(status)) {
                sql.append(" AND (bt.status = 'OVERDUE' OR (bt.status = 'ISSUED' AND bt.due_date < CURRENT_DATE))");
            } else {
                sql.append(" AND bt.status = ?");
                params.add(status.trim().toUpperCase());
            }
        }
    }

    private BorrowTransaction mapRow(ResultSet rs) throws SQLException {
        BorrowTransaction tx = new BorrowTransaction();
        tx.setId(rs.getLong("id"));
        tx.setBookId(rs.getLong("book_id"));
        tx.setBookTitle(rs.getString("book_title"));
        tx.setBookIsbn(rs.getString("book_isbn"));
        tx.setMemberId(rs.getLong("member_id"));
        tx.setMemberName(rs.getString("member_name"));
        tx.setMemberEmail(rs.getString("member_email"));
        tx.setMembershipCode(rs.getString("membership_code"));
        tx.setIssuedBy(rs.getLong("issued_by"));
        tx.setIssuedByName(rs.getString("issued_by_name"));
        Date issue = rs.getDate("issue_date");
        Date due = rs.getDate("due_date");
        Date ret = rs.getDate("return_date");
        if (issue != null) tx.setIssueDate(issue.toLocalDate());
        if (due != null) tx.setDueDate(due.toLocalDate());
        if (ret != null) tx.setReturnDate(ret.toLocalDate());

        String dbStatus = rs.getString("status");
        if ("ISSUED".equals(dbStatus) && tx.getDueDate() != null && tx.getDueDate().isBefore(LocalDate.now())) {
            tx.setStatus("OVERDUE");
        } else {
            tx.setStatus(dbStatus);
        }
        tx.setFineAmount(rs.getBigDecimal("fine_amount"));
        tx.setRemarks(rs.getString("remarks"));
        Timestamp c = rs.getTimestamp("created_at");
        Timestamp u = rs.getTimestamp("updated_at");
        if (c != null) tx.setCreatedAt(c.toInstant());
        if (u != null) tx.setUpdatedAt(u.toInstant());
        return tx;
    }
}
