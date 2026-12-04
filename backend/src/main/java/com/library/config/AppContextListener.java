package com.library.config;

import com.library.dao.UserDao;
import com.library.model.User;
import com.library.util.PasswordUtil;
import com.library.util.ValidationUtil;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.SessionCookieConfig;
import jakarta.servlet.annotation.WebListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Initializes the database pool, verifies connectivity, configures session cookie security,
 * and safely bootstraps the initial Admin account if none exists.
 */
@WebListener
public class AppContextListener implements ServletContextListener {
    private static final Logger log = LoggerFactory.getLogger(AppContextListener.class);

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        SessionCookieConfig cookieConfig = sce.getServletContext().getSessionCookieConfig();
        if (cookieConfig != null) {
            cookieConfig.setHttpOnly(true);
            cookieConfig.setAttribute("SameSite", "Lax");
        }

        try {
            DatabaseConfig.init();
            if (!DatabaseConfig.verifyConnectivity()) {
                log.error("Database connectivity check failed on startup.");
                return;
            }
            log.info("Database connection pool initialized and verified.");
            bootstrapInitialAdmin();
        } catch (Exception ex) {
            log.error("Startup initialization error: {}", ex.getMessage());
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        DatabaseConfig.shutdown();
        log.info("Database connection pool closed.");
    }

    private void bootstrapInitialAdmin() {
        UserDao userDao = new UserDao();
        try {
            if (userDao.existsAnyAdmin()) {
                return; // Bootstrap is locked once an Admin exists
            }

            String email = System.getenv("ADMIN_INIT_EMAIL");
            String password = System.getenv("ADMIN_INIT_PASSWORD");
            String name = System.getenv("ADMIN_INIT_NAME");

            if (email == null || email.isBlank() || password == null || password.isBlank()) {
                log.warn("No ADMIN account exists and ADMIN_INIT_EMAIL/ADMIN_INIT_PASSWORD are not set.");
                return;
            }

            String validEmail = ValidationUtil.requireValidEmail(email);
            String validName = (name != null && !name.isBlank()) ? name.trim() : "Library Administrator";

            User admin = new User();
            admin.setFullName(validName);
            admin.setEmail(validEmail);
            admin.setPasswordHash(PasswordUtil.hash(password));
            admin.setRole("ADMIN");
            admin.setStatus("ACTIVE");

            userDao.createUser(admin);
            log.info("Initial ADMIN account bootstrapped for {}", validEmail);
        } catch (Exception ex) {
            log.error("Initial admin bootstrap skipped or failed: {}", ex.getMessage());
        }
    }
}
