package com.library.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Handles CORS headers and OPTIONS preflight requests for cross-origin frontend deployments (e.g., Vercel -> Render).
 */
@WebFilter("/api/*")
public class CorsFilter implements Filter {
    private final Set<String> allowedOrigins;

    public CorsFilter() {
        this(System.getenv("CORS_ALLOWED_ORIGIN"));
    }

    public CorsFilter(String rawAllowedOrigins) {
        this.allowedOrigins = parseAllowedOrigins(rawAllowedOrigins);
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String origin = req.getHeader("Origin");
        if (origin != null && !origin.isBlank() && allowedOrigins.contains(origin.trim())) {
            resp.setHeader("Access-Control-Allow-Origin", origin.trim());
            resp.setHeader("Vary", "Origin");
            resp.setHeader("Access-Control-Allow-Credentials", "true");
            resp.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS");
            resp.setHeader("Access-Control-Allow-Headers", "Content-Type, X-CSRF-Token");
            resp.setHeader("Access-Control-Expose-Headers", "X-CSRF-Token");
        }

        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
            return;
        }

        chain.doFilter(request, response);
    }

    private Set<String> parseAllowedOrigins(String raw) {
        if (raw == null || raw.isBlank()) {
            return Collections.emptySet();
        }
        Set<String> set = new HashSet<>();
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty() && !"*".equals(trimmed)) {
                set.add(trimmed);
            }
        }
        return Collections.unmodifiableSet(set);
    }
}
