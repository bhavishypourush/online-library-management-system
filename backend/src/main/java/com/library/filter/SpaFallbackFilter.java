package com.library.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;

import java.io.IOException;

/**
 * Forwards React SPA client-side routes to /index.html without interfering with /api/* or static assets.
 */
@WebFilter("/*")
public class SpaFallbackFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        String uri = req.getRequestURI();
        String contextPath = req.getContextPath();
        String path = (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath))
                ? uri.substring(contextPath.length())
                : uri;

        if ("GET".equalsIgnoreCase(req.getMethod())
                && !path.startsWith("/api/")
                && !path.equals("/")
                && !path.contains(".")) {
            RequestDispatcher dispatcher = req.getRequestDispatcher("/index.html");
            dispatcher.forward(request, response);
            return;
        }

        chain.doFilter(request, response);
    }
}
