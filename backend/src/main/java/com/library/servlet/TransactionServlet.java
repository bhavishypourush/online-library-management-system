package com.library.servlet;

import com.library.model.BorrowTransaction;
import com.library.service.TransactionService;
import com.library.util.AppException;
import com.library.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@WebServlet(urlPatterns = {"/api/admin/transactions/*", "/api/member/transactions/*"})
public class TransactionServlet extends HttpServlet {
    private final TransactionService transactionService = new TransactionService();

    private static class IssueRequest {
        Long bookId;
        Long memberId;
        String issueDate;
        String dueDate;
        String remarks;
    }

    private static class ReturnRequest {
        String returnDate;
        String remarks;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            boolean isMemberRoute = "/api/member/transactions".equals(req.getServletPath());
            Long memberId = isMemberRoute ? getSessionUserId(req) : null;
            String query = req.getParameter("q");
            String status = req.getParameter("status");
            int page = parseIntOrDefault(req.getParameter("page"), 1);
            int size = parseIntOrDefault(req.getParameter("size"), 15);

            JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK,
                    transactionService.listTransactions(query, status, memberId, page, size));
        } catch (AppException ex) {
            JsonUtil.writeError(resp, ex.getStatusCode(), ex.getMessage());
        } catch (Exception ex) {
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Internal server error");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            boolean isMemberRoute = req.getServletPath().startsWith("/api/member/");
            String pathInfo = req.getPathInfo();
            if ("/issue".equals(pathInfo)) {
                IssueRequest body = JsonUtil.readBody(req, IssueRequest.class);
                if (body.bookId == null) {
                    throw new AppException(400, "bookId is required");
                }
                long actorId = getSessionUserId(req);
                long memberId = isMemberRoute ? actorId : (body.memberId != null ? body.memberId : 0L);
                if (memberId <= 0) {
                    throw new AppException(400, "memberId is required");
                }
                LocalDate issueDate = parseDateOrNull(body.issueDate);
                LocalDate dueDate = parseDateOrNull(body.dueDate);
                BorrowTransaction tx = transactionService.issueBook(
                        body.bookId, memberId, actorId, issueDate, dueDate, body.remarks
                );
                JsonUtil.writeSuccess(resp, HttpServletResponse.SC_CREATED, tx);
                return;
            }

            if (pathInfo != null && pathInfo.endsWith("/return")) {
                long txId = parseReturnId(pathInfo);
                if (isMemberRoute) {
                    long memberId = getSessionUserId(req);
                    BorrowTransaction existing = transactionService.getTransaction(txId);
                    if (existing.getMemberId() != memberId) {
                        throw new AppException(403, "You can only return your own borrowed books");
                    }
                }
                ReturnRequest body = new ReturnRequest();
                if (req.getContentLength() > 0) {
                    body = JsonUtil.readBody(req, ReturnRequest.class);
                }
                LocalDate returnDate = parseDateOrNull(body.returnDate);
                BorrowTransaction tx = transactionService.returnBook(txId, returnDate, body.remarks);
                JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, tx);
                return;
            }

            JsonUtil.writeError(resp, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found");
        } catch (AppException ex) {
            JsonUtil.writeError(resp, ex.getStatusCode(), ex.getMessage());
        } catch (Exception ex) {
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Internal server error");
        }
    }

    private long getSessionUserId(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            throw new AppException(401, "Authentication required");
        }
        return (Long) session.getAttribute("userId");
    }

    private long parseReturnId(String pathInfo) {
        String[] parts = pathInfo.substring(1).split("/");
        if (parts.length < 2) {
            throw new AppException(400, "Transaction ID is required");
        }
        try {
            return Long.parseLong(parts[0]);
        } catch (NumberFormatException ex) {
            throw new AppException(400, "Invalid transaction ID");
        }
    }

    private LocalDate parseDateOrNull(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException ex) {
            throw new AppException(400, "Invalid date format (expected YYYY-MM-DD)");
        }
    }

    private int parseIntOrDefault(String value, int fallback) {
        if (value == null || value.isBlank()) return fallback;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
