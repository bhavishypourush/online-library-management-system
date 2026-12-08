package com.library.servlet;

import com.library.config.DatabaseConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Readiness endpoint that verifies database connectivity.
 */
@WebServlet("/api/ready")
public class ReadyServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        boolean dbUp = false;
        try {
            dbUp = DatabaseConfig.verifyConnectivity();
        } catch (Exception ignored) {
            dbUp = false;
        }

        if (dbUp) {
            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().write("{\"status\":\"ready\",\"database\":\"up\"}");
        } else {
            resp.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            resp.getWriter().write("{\"status\":\"not_ready\",\"database\":\"down\"}");
        }
    }
}
