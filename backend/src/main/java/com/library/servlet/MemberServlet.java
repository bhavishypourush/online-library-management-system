package com.library.servlet;

import com.library.model.User;
import com.library.service.MemberService;
import com.library.service.TransactionService;
import com.library.util.AppException;
import com.library.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet(urlPatterns = {"/api/admin/members/*", "/api/member/profile"})
public class MemberServlet extends HttpServlet {
    private final MemberService memberService = new MemberService();
    private final TransactionService transactionService = new TransactionService();

    private static class MemberRequest {
        String fullName;
        String email;
        String password;
        String membershipCode;
        String phone;
        String department;
        String status;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            if ("/api/member/profile".equals(req.getServletPath())) {
                long memberId = getSessionUserId(req);
                JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, memberService.getMember(memberId));
                return;
            }

            String pathInfo = req.getPathInfo();
            if (pathInfo != null && !pathInfo.equals("/")) {
                long id = parseId(pathInfo);
                User member = memberService.getMember(id);
                Map<String, Object> history = transactionService.listTransactions(null, "ALL", id, 1, 20);
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("member", member);
                payload.put("transactions", history.get("items"));
                JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, payload);
                return;
            }

            String query = req.getParameter("q");
            String status = req.getParameter("status");
            int page = parseIntOrDefault(req.getParameter("page"), 1);
            int size = parseIntOrDefault(req.getParameter("size"), 12);
            JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, memberService.listMembers(query, status, page, size));
        } catch (AppException ex) {
            JsonUtil.writeError(resp, ex.getStatusCode(), ex.getMessage());
        } catch (Exception ex) {
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Internal server error");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            MemberRequest body = JsonUtil.readBody(req, MemberRequest.class);
            User created = memberService.createMember(
                    body.fullName, body.email, body.password, body.membershipCode, body.phone, body.department
            );
            JsonUtil.writeSuccess(resp, HttpServletResponse.SC_CREATED, created);
        } catch (AppException ex) {
            JsonUtil.writeError(resp, ex.getStatusCode(), ex.getMessage());
        } catch (Exception ex) {
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Internal server error");
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            MemberRequest body = JsonUtil.readBody(req, MemberRequest.class);
            if ("/api/member/profile".equals(req.getServletPath())) {
                long memberId = getSessionUserId(req);
                User updated = memberService.updateOwnProfile(memberId, body.fullName, body.phone, body.department);
                JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, updated);
                return;
            }

            long id = parseId(req.getPathInfo());
            User updated = memberService.updateMember(
                    id, body.fullName, body.email, body.membershipCode, body.phone, body.department, body.status
            );
            JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, updated);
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

    private long parseId(String pathInfo) {
        if (pathInfo == null || pathInfo.equals("/")) {
            throw new AppException(400, "Member ID is required");
        }
        try {
            return Long.parseLong(pathInfo.substring(1).split("/")[0]);
        } catch (NumberFormatException ex) {
            throw new AppException(400, "Invalid member ID");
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
