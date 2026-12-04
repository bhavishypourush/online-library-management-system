package com.library.servlet;

import com.library.service.NotificationService;
import com.library.util.AppException;
import com.library.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Map;

@WebServlet(urlPatterns = {"/api/admin/notifications/*", "/api/member/notifications/*"})
public class NotificationServlet extends HttpServlet {
    private final NotificationService notificationService = new NotificationService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            boolean isAdmin = req.getServletPath().startsWith("/api/admin/");
            if (isAdmin) {
                JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, notificationService.getAdminNotifications());
            } else {
                long memberId = getSessionUserId(req);
                JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, notificationService.getMemberNotifications(memberId));
            }
        } catch (AppException ex) {
            JsonUtil.writeError(resp, ex.getStatusCode(), ex.getMessage());
        } catch (Exception ex) {
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Internal server error");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleMark(req, resp);
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleMark(req, resp);
    }

    private void handleMark(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            boolean isAdmin = req.getServletPath().startsWith("/api/admin/");
            String pathInfo = req.getPathInfo();

            if ("/read-all".equals(pathInfo)) {
                if (isAdmin) {
                    notificationService.markAllReadForAdmin();
                } else {
                    notificationService.markAllReadForMember(getSessionUserId(req));
                }
                JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, Map.of("message", "All notifications marked as read"));
                return;
            }

            if (pathInfo != null && pathInfo.endsWith("/read")) {
                long id = parseId(pathInfo);
                if (isAdmin) {
                    notificationService.markReadForAdmin(id);
                } else {
                    notificationService.markReadForMember(id, getSessionUserId(req));
                }
                JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, Map.of("message", "Notification marked as read"));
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

    private long parseId(String pathInfo) {
        String[] parts = pathInfo.substring(1).split("/");
        if (parts.length < 2) {
            throw new AppException(400, "Notification ID is required");
        }
        try {
            return Long.parseLong(parts[0]);
        } catch (NumberFormatException ex) {
            throw new AppException(400, "Invalid notification ID");
        }
    }
}
