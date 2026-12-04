package com.library.servlet;

import com.library.service.MemberService;
import com.library.service.NotificationService;
import com.library.service.ReportService;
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
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet(urlPatterns = {"/api/admin/dashboard", "/api/admin/reports", "/api/member/dashboard"})
public class ReportServlet extends HttpServlet {
    private final ReportService reportService = new ReportService();
    private final MemberService memberService = new MemberService();
    private final TransactionService transactionService = new TransactionService();
    private final NotificationService notificationService = new NotificationService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String path = req.getServletPath();
            if ("/api/admin/dashboard".equals(path)) {
                JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, reportService.getAdminDashboard());
                return;
            }
            if ("/api/admin/reports".equals(path)) {
                LocalDate from = parseDateOrNull(req.getParameter("from"));
                LocalDate to = parseDateOrNull(req.getParameter("to"));
                JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, reportService.getReports(from, to));
                return;
            }
            if ("/api/member/dashboard".equals(path)) {
                long memberId = getSessionUserId(req);
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("profile", memberService.getMember(memberId));
                payload.put("activeTransactions", transactionService.listTransactions(null, "ISSUED", memberId, 1, 10).get("items"));
                payload.put("overdueTransactions", transactionService.listTransactions(null, "OVERDUE", memberId, 1, 10).get("items"));
                payload.put("totalHistoryCount", transactionService.listTransactions(null, "ALL", memberId, 1, 1).get("total"));
                payload.put("notifications", notificationService.getMemberNotifications(memberId));
                JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, payload);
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

    private LocalDate parseDateOrNull(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException ex) {
            throw new AppException(400, "Invalid date format (expected YYYY-MM-DD)");
        }
    }
}
