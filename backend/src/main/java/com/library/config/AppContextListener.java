package com.library.config;

import com.library.dao.UserDao;
import com.library.model.User;
import com.library.util.PasswordUtil;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.SessionCookieConfig;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Initializes the database pool, ensures backward-compatible username schema,
 * and idempotently provisions the demo Librarian and Member accounts.
 */
public class AppContextListener implements ServletContextListener {
    private static final Logger LOGGER = Logger.getLogger(AppContextListener.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        LOGGER.info("AppContextListener contextInitialized started");

        SessionCookieConfig cookieConfig = sce.getServletContext().getSessionCookieConfig();
        if (cookieConfig != null) {
            cookieConfig.setHttpOnly(true);
            String corsOrigins = System.getenv("CORS_ALLOWED_ORIGIN");
            if (corsOrigins != null && !corsOrigins.isBlank()) {
                cookieConfig.setSecure(true);
                cookieConfig.setAttribute("SameSite", "None");
            } else {
                cookieConfig.setAttribute("SameSite", "Lax");
            }
        }

        try {
            LOGGER.info("Calling DatabaseConfig.init()...");
            DatabaseConfig.init();
            LOGGER.info("DatabaseConfig.init() completed successfully.");

            LOGGER.info("Calling DatabaseConfig.verifyConnectivity()...");
            if (!DatabaseConfig.verifyConnectivity()) {
                LOGGER.severe("DatabaseConfig.verifyConnectivity() returned false on startup.");
                throw new IllegalStateException("Database connectivity check failed on startup.");
            }
            LOGGER.info("DatabaseConfig.verifyConnectivity() succeeded.");

            ensureUsernameSchema();
            provisionDemoAccounts();
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Startup initialization failed", ex);
            throw new IllegalStateException("Application startup failed: database initialization error", ex);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        DatabaseConfig.shutdown();
        LOGGER.info("Database connection pool closed.");
    }

    private void ensureUsernameSchema() {
        String alterSql = "ALTER TABLE users ADD COLUMN IF NOT EXISTS username VARCHAR(60)";
        String indexSql = "CREATE UNIQUE INDEX IF NOT EXISTS idx_users_username_lower "
                        + "ON users (LOWER(username)) WHERE username IS NOT NULL";
        try (Connection conn = DatabaseConfig.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(alterSql)) {
                ps.execute();
            }
            try (PreparedStatement ps = conn.prepareStatement(indexSql)) {
                ps.execute();
            }
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Username schema check failed", ex);
        }
    }

    private void provisionDemoAccounts() {
        UserDao userDao = new UserDao();
        try {
            if (userDao.findByUsername("admin").isEmpty()) {
                User admin = new User();
                admin.setUsername("admin");
                admin.setFullName("Library Admin");
                admin.setEmail("admin@library.local");
                admin.setPasswordHash(PasswordUtil.hash("@123"));
                admin.setRole("ADMIN");
                admin.setStatus("ACTIVE");
                userDao.createUser(admin);
                LOGGER.info("Demo ADMIN account 'admin' provisioned.");
            }

            if (userDao.findByUsername("member").isEmpty()) {
                User member = new User();
                member.setUsername("member");
                member.setFullName("Demo Member");
                member.setEmail("member@library.local");
                member.setPasswordHash(PasswordUtil.hash("@123"));
                member.setRole("MEMBER");
                member.setMembershipCode("LIB-DEMO-001");
                member.setDepartment("Computer Science");
                member.setStatus("ACTIVE");
                userDao.createUser(member);
                LOGGER.info("Demo MEMBER account 'member' provisioned.");
            }
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Demo account provisioning skipped or failed", ex);
        }
    }
}
