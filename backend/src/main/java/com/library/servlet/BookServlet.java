package com.library.servlet;

import com.library.model.Book;
import com.library.service.BookService;
import com.library.util.AppException;
import com.library.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

@WebServlet(urlPatterns = {"/api/admin/books/*", "/api/member/books/*"})
public class BookServlet extends HttpServlet {
    private final BookService bookService = new BookService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String pathInfo = req.getPathInfo();
            if (pathInfo != null && !pathInfo.equals("/")) {
                long id = parseId(pathInfo);
                JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, bookService.getBook(id));
                return;
            }

            boolean isAdmin = req.getServletPath().startsWith("/api/admin/");
            boolean includeInactive = isAdmin && "true".equalsIgnoreCase(req.getParameter("includeInactive"));
            String query = req.getParameter("q");
            String category = req.getParameter("category");
            String availability = req.getParameter("availability");
            int page = parseIntOrDefault(req.getParameter("page"), 1);
            int size = parseIntOrDefault(req.getParameter("size"), 12);

            Map<String, Object> result = bookService.listBooks(query, category, availability, includeInactive, page, size);
            JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, result);
        } catch (AppException ex) {
            JsonUtil.writeError(resp, ex.getStatusCode(), ex.getMessage());
        } catch (Exception ex) {
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Internal server error");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Book input = JsonUtil.readBody(req, Book.class);
            Book created = bookService.createBook(input);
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
            long id = parseId(req.getPathInfo());
            Book input = JsonUtil.readBody(req, Book.class);
            Book updated = bookService.updateBook(id, input);
            JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, updated);
        } catch (AppException ex) {
            JsonUtil.writeError(resp, ex.getStatusCode(), ex.getMessage());
        } catch (Exception ex) {
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Internal server error");
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            long id = parseId(req.getPathInfo());
            String message = bookService.deleteOrDeactivateBook(id);
            JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, Map.of("message", message));
        } catch (AppException ex) {
            JsonUtil.writeError(resp, ex.getStatusCode(), ex.getMessage());
        } catch (Exception ex) {
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Internal server error");
        }
    }

    private long parseId(String pathInfo) {
        if (pathInfo == null || pathInfo.equals("/")) {
            throw new AppException(400, "Book ID is required");
        }
        try {
            return Long.parseLong(pathInfo.substring(1).split("/")[0]);
        } catch (NumberFormatException ex) {
            throw new AppException(400, "Invalid book ID");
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
