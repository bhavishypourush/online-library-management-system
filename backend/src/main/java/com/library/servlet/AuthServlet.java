package com.library.servlet;

import com.library.model.User;
import com.library.service.AuthService;
import com.library.util.AppException;
import com.library.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Handles Admin/Member login, logout, and current session inspection.
 */
@WebServlet("/api/auth/*")
public class AuthServlet extends HttpServlet {
    private static final Logger LOGGER = Logger.getLogger(AuthServlet.class.getName());
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private final AuthService authService = new AuthService();

    private static class LoginRequest {
        String username;
        String password;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo();
        try {
            if ("/admin/login".equals(path)) {
                handleLogin(req, resp, "ADMIN");
            } else if ("/member/login".equals(path)) {
                handleLogin(req, resp, "MEMBER");
            } else if ("/logout".equals(path)) {
                handleLogout(req, resp);
            } else {
                JsonUtil.writeError(resp, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found");
            }
        } catch (AppException ex) {
            JsonUtil.writeError(resp, ex.getStatusCode(), ex.getMessage());
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Unhandled error in AuthServlet.doPost for path=" + path, ex);
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Internal server error");
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo();
        try {
            if ("/me".equals(path)) {
                HttpSession session = req.getSession(false);
                if (session == null || session.getAttribute("userId") == null) {
                    JsonUtil.writeError(resp, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required");
                    return;
                }
                long userId = (Long) session.getAttribute("userId");
                String csrfToken = (String) session.getAttribute("csrfToken");
                User user = authService.getCurrentUser(userId);
                if (csrfToken != null) {
                    resp.setHeader("X-CSRF-Token", csrfToken);
                }
                JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, buildAuthPayload(user, csrfToken));
            } else {
                JsonUtil.writeError(resp, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found");
            }
        } catch (AppException ex) {
            JsonUtil.writeError(resp, ex.getStatusCode(), ex.getMessage());
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Unhandled error in AuthServlet.doPost for path=" + path, ex);
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Internal server error");
        }
    }

    private void handleLogin(HttpServletRequest req, HttpServletResponse resp, String expectedRole) throws IOException {
        LoginRequest body = JsonUtil.readBody(req, LoginRequest.class);
        User user = authService.login(body.username, body.password, expectedRole);

        HttpSession session = req.getSession(true);
        req.changeSessionId(); // Prevent session fixation

        String csrfToken = generateCsrfToken();
        session.setAttribute("userId", user.getId());
        session.setAttribute("role", user.getRole());
        session.setAttribute("csrfToken", csrfToken);

        resp.setHeader("X-CSRF-Token", csrfToken);
        JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, buildAuthPayload(user, csrfToken));
    }

    private void handleLogout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, Map.of("message", "Logged out successfully"));
    }

    private Map<String, Object> buildAuthPayload(User user, String csrfToken) {
        Map<String, Object> userMap = new LinkedHashMap<>();
        userMap.put("id", user.getId());
        userMap.put("username", user.getUsername());
        userMap.put("fullName", user.getFullName());
        userMap.put("email", user.getEmail());
        userMap.put("role", user.getRole());
        userMap.put("membershipCode", user.getMembershipCode());
        userMap.put("department", user.getDepartment());
        userMap.put("status", user.getStatus());

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("user", userMap);
        payload.put("csrfToken", csrfToken);
        return payload;
    }

    private String generateCsrfToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
