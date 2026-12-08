package com.library.filter;

import com.library.util.JsonUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;

/**
 * Enforces session authentication, role-based authorization, and CSRF protection on /api/* routes.
 */
@WebFilter("/api/*")
public class AuthFilter implements Filter {
    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/health",
            "/api/ready",
            "/api/auth/admin/login",
            "/api/auth/member/login"
    );

    private static final Set<String> STATE_CHANGING_METHODS = Set.of(
            "POST", "PUT", "PATCH", "DELETE"
    );

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        // Allow CORS preflight requests without authentication.
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        String path = extractApiPath(req);
        if (PUBLIC_PATHS.contains(path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null || session.getAttribute("role") == null) {
            JsonUtil.writeError(resp, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required");
            return;
        }

        String role = (String) session.getAttribute("role");
        if (path.startsWith("/api/admin/") && !"ADMIN".equals(role)) {
            JsonUtil.writeError(resp, HttpServletResponse.SC_FORBIDDEN, "Admin privileges required");
            return;
        }
        if (path.startsWith("/api/member/") && !"MEMBER".equals(role)) {
            JsonUtil.writeError(resp, HttpServletResponse.SC_FORBIDDEN, "Member privileges required");
            return;
        }

        if (STATE_CHANGING_METHODS.contains(req.getMethod().toUpperCase())) {
            String expectedCsrf = (String) session.getAttribute("csrfToken");
            String providedCsrf = req.getHeader("X-CSRF-Token");
            if (!constantTimeEquals(expectedCsrf, providedCsrf)) {
                JsonUtil.writeError(resp, HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF token");
                return;
            }
        }

        chain.doFilter(request, response);
    }

    private String extractApiPath(HttpServletRequest req) {
        String uri = req.getRequestURI();
        String contextPath = req.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
            return uri.substring(contextPath.length());
        }
        return uri;
    }

    private boolean constantTimeEquals(String expected, String provided) {
        if (expected == null || provided == null || expected.isEmpty()) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8)
        );
    }
}
