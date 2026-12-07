package com.library.service;

import com.library.dao.UserDao;
import com.library.model.User;
import com.library.util.AppException;
import com.library.util.PasswordUtil;
import com.library.util.ValidationUtil;

import java.sql.SQLException;

/**
 * Handles Admin and Member authentication and role isolation.
 */
public class AuthService {
    private final UserDao userDao;

    public AuthService() {
        this(new UserDao());
    }

    public AuthService(UserDao userDao) {
        this.userDao = userDao;
    }

    public User login(String username, String password, String expectedRole) {
        String validUsername = ValidationUtil.requireNonBlank(username, "Username").toLowerCase();
        String validPassword = ValidationUtil.requireNonBlank(password, "Password");

        try {
            User user = userDao.findByUsername(validUsername)
                    .orElseThrow(() -> new AppException(401, "Invalid username or password"));

            if (!PasswordUtil.verify(validPassword, user.getPasswordHash())) {
                throw new AppException(401, "Invalid username or password");
            }

            if (!expectedRole.equals(user.getRole())) {
                throw new AppException(403, "Access denied for this login portal");
            }

            if (!"ACTIVE".equals(user.getStatus())) {
                throw new AppException(403, "Account is suspended. Please contact the administrator.");
            }

            return user;
        } catch (SQLException ex) {
            throw new AppException(500, "Unable to process login at this time");
        }
    }

    public User getCurrentUser(long userId) {
        try {
            User user = userDao.findById(userId)
                    .orElseThrow(() -> new AppException(401, "Session user not found"));
            if (!"ACTIVE".equals(user.getStatus())) {
                throw new AppException(403, "Account is suspended");
            }
            return user;
        } catch (SQLException ex) {
            throw new AppException(500, "Unable to load user profile");
        }
    }
}
