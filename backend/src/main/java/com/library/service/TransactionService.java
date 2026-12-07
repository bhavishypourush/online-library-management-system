package com.library.service;

import com.library.config.DatabaseConfig;
import com.library.dao.NotificationDao;
import com.library.dao.TransactionDao;
import com.library.model.BorrowTransaction;
import com.library.util.AppException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TransactionService {
    public static final int MAX_ACTIVE_BORROWS = 5;
    public static final BigDecimal DAILY_FINE_RATE = new BigDecimal("5.00");

    private final TransactionDao transactionDao;
    private final NotificationDao notificationDao;

    public TransactionService() {
        this(new TransactionDao(), new NotificationDao());
    }

    public TransactionService(TransactionDao transactionDao, NotificationDao notificationDao) {
        this.transactionDao = transactionDao;
        this.notificationDao = notificationDao;
    }

    public Map<String, Object> listTransactions(String query, String status, Long memberId, int page, int size) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(100, Math.max(1, size));
        int offset = (safePage - 1) * safeSize;
        try {
            List<BorrowTransaction> items = transactionDao.findAll(query, status, memberId, safeSize, offset);
            long total = transactionDao.countAll(query, status, memberId);
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("items", items);
            res.put("total", total);
            res.put("page", safePage);
            res.put("size", safeSize);
            return res;
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to load transactions");
        }
    }

    public BorrowTransaction getTransaction(long id) {
        try {
            return transactionDao.findById(id)
                    .orElseThrow(() -> new AppException(404, "Transaction not found"));
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to load transaction");
        }
    }

    public BorrowTransaction issueBook(long bookId, long memberId, long adminId, LocalDate issueDate, LocalDate dueDate, String remarks) {
        LocalDate safeIssue = issueDate != null ? issueDate : LocalDate.now();
        LocalDate safeDue = dueDate != null ? dueDate : safeIssue.plusDays(14);
        if (safeDue.isBefore(safeIssue)) {
            throw new AppException(400, "Due date cannot be before issue date");
        }

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // 1. Verify member is ACTIVE
                String memberSql = "SELECT full_name, role, status FROM users WHERE id = ?";
                String memberStatus;
                try (PreparedStatement ps = conn.prepareStatement(memberSql)) {
                    ps.setLong(1, memberId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next() || !"MEMBER".equals(rs.getString("role"))) {
                            throw new AppException(404, "Member not found");
                        }
                        memberStatus = rs.getString("status");
                    }
                }
                if (!"ACTIVE".equals(memberStatus)) {
                    throw new AppException(403, "Cannot issue books to a suspended member");
                }

                // 2. Lock book row to prevent concurrent over-borrowing
                String bookSql = "SELECT title, available_copies, is_active FROM books WHERE id = ? FOR UPDATE";
                String bookTitle;
                int availableCopies;
                boolean bookActive;
                try (PreparedStatement ps = conn.prepareStatement(bookSql)) {
                    ps.setLong(1, bookId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new AppException(404, "Book not found");
                        }
                        bookTitle = rs.getString("title");
                        availableCopies = rs.getInt("available_copies");
                        bookActive = rs.getBoolean("is_active");
                    }
                }
                if (!bookActive) {
                    throw new AppException(400, "Cannot issue an inactive book");
                }
                if (availableCopies <= 0) {
                    throw new AppException(409, "No available copies of this book");
                }

                // 3. Enforce borrow limits & duplicate check
                if (transactionDao.countActiveByMember(conn, memberId) >= MAX_ACTIVE_BORROWS) {
                    throw new AppException(409, "Member has reached the maximum active borrow limit (" + MAX_ACTIVE_BORROWS + ")");
                }
                if (transactionDao.hasActiveBookForMember(conn, memberId, bookId)) {
                    throw new AppException(409, "Member already has an active copy of this book");
                }

                // 4. Insert transaction, decrement inventory, create notification
                long txId = transactionDao.insertIssue(conn, bookId, memberId, adminId, safeIssue, safeDue, remarks);

                String decSql = "UPDATE books SET available_copies = available_copies - 1, updated_at = NOW() WHERE id = ? AND available_copies > 0";
                try (PreparedStatement ps = conn.prepareStatement(decSql)) {
                    ps.setLong(1, bookId);
                    if (ps.executeUpdate() == 0) {
                        throw new AppException(409, "No available copies remaining");
                    }
                }

                notificationDao.create(
                        conn,
                        memberId,
                        "Book Issued: " + bookTitle,
                        "You have been issued \"" + bookTitle + "\". Due date: " + safeDue + ".",
                        "BOOK_ISSUED",
                        txId
                );

                conn.commit();
                return transactionDao.findById(txId)
                        .orElseThrow(() -> new AppException(500, "Transaction created but could not be loaded"));
            } catch (AppException ex) {
                conn.rollback();
                throw ex;
            } catch (Exception ex) {
                conn.rollback();
                throw new AppException(500, "Failed to issue book");
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new AppException(500, "Database error while issuing book");
        }
    }

    public BorrowTransaction returnBook(long txId, LocalDate returnDate, String remarks) {
        LocalDate safeReturn = returnDate != null ? returnDate : LocalDate.now();

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String txSql = "SELECT bt.book_id, bt.member_id, bt.due_date, bt.status, b.title "
                             + "FROM borrow_transactions bt JOIN books b ON bt.book_id = b.id "
                             + "WHERE bt.id = ? FOR UPDATE";
                long bookId;
                long memberId;
                LocalDate dueDate;
                String status;
                String bookTitle;

                try (PreparedStatement ps = conn.prepareStatement(txSql)) {
                    ps.setLong(1, txId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new AppException(404, "Transaction not found");
                        }
                        bookId = rs.getLong("book_id");
                        memberId = rs.getLong("member_id");
                        dueDate = rs.getDate("due_date").toLocalDate();
                        status = rs.getString("status");
                        bookTitle = rs.getString("title");
                    }
                }

                if ("RETURNED".equals(status)) {
                    throw new AppException(409, "This book has already been returned");
                }

                BigDecimal fine = calculateFine(dueDate, safeReturn);
                transactionDao.markReturned(conn, txId, safeReturn, fine, remarks);

                String incSql = "UPDATE books SET available_copies = LEAST(total_copies, available_copies + 1), updated_at = NOW() WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(incSql)) {
                    ps.setLong(1, bookId);
                    ps.executeUpdate();
                }

                String msg = fine.compareTo(BigDecimal.ZERO) > 0
                        ? "Returned \"" + bookTitle + "\" on " + safeReturn + ". Overdue fine: $" + fine + "."
                        : "Returned \"" + bookTitle + "\" on " + safeReturn + " with no fine.";

                notificationDao.create(
                        conn,
                        memberId,
                        "Book Returned: " + bookTitle,
                        msg,
                        "BOOK_RETURNED",
                        txId
                );

                conn.commit();
                return transactionDao.findById(txId)
                        .orElseThrow(() -> new AppException(500, "Transaction updated but could not be loaded"));
            } catch (AppException ex) {
                conn.rollback();
                throw ex;
            } catch (Exception ex) {
                conn.rollback();
                throw new AppException(500, "Failed to process book return");
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new AppException(500, "Database error while returning book");
        }
    }

    public static BigDecimal calculateFine(LocalDate dueDate, LocalDate returnDate) {
        if (dueDate == null || returnDate == null || !returnDate.isAfter(dueDate)) {
            return BigDecimal.ZERO.setScale(2);
        }
        long overdueDays = ChronoUnit.DAYS.between(dueDate, returnDate);
        return DAILY_FINE_RATE.multiply(BigDecimal.valueOf(overdueDays));
    }
}
