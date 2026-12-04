package com.library.service;

import com.library.dao.UserDao;
import com.library.model.User;
import com.library.util.AppException;
import com.library.util.PasswordUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthServiceTest {
    private AuthService authService;

    @BeforeEach
    void setUp() {
        Map<String, User> users = new HashMap<>();

        User admin = new User();
        admin.setId(1L);
        admin.setFullName("Admin User");
        admin.setEmail("admin@library.edu");
        admin.setPasswordHash(PasswordUtil.hash("AdminPass123!"));
        admin.setRole("ADMIN");
        admin.setStatus("ACTIVE");
        users.put(admin.getEmail(), admin);

        User member = new User();
        member.setId(2L);
        member.setFullName("Student Member");
        member.setEmail("student@library.edu");
        member.setPasswordHash(PasswordUtil.hash("MemberPass123!"));
        member.setRole("MEMBER");
        member.setStatus("ACTIVE");
        users.put(member.getEmail(), member);

        User suspended = new User();
        suspended.setId(3L);
        suspended.setFullName("Suspended Member");
        suspended.setEmail("suspended@library.edu");
        suspended.setPasswordHash(PasswordUtil.hash("MemberPass123!"));
        suspended.setRole("MEMBER");
        suspended.setStatus("SUSPENDED");
        users.put(suspended.getEmail(), suspended);

        UserDao stubDao = new UserDao() {
            @Override
            public Optional<User> findByEmail(String email) {
                return Optional.ofNullable(users.get(email.toLowerCase()));
            }

            @Override
            public Optional<User> findById(long id) {
                return users.values().stream().filter(u -> u.getId() == id).findFirst();
            }
        };

        authService = new AuthService(stubDao);
    }

    @Test
    void adminCanLoginThroughAdminPortal() {
        User loggedIn = authService.login("admin@library.edu", "AdminPass123!", "ADMIN");
        assertEquals("ADMIN", loggedIn.getRole());
    }

    @Test
    void memberCanLoginThroughMemberPortal() {
        User loggedIn = authService.login("student@library.edu", "MemberPass123!", "MEMBER");
        assertEquals("MEMBER", loggedIn.getRole());
    }

    @Test
    void adminCannotLoginThroughMemberPortal() {
        AppException ex = assertThrows(AppException.class,
                () -> authService.login("admin@library.edu", "AdminPass123!", "MEMBER"));
        assertEquals(403, ex.getStatusCode());
    }

    @Test
    void memberCannotLoginThroughAdminPortal() {
        AppException ex = assertThrows(AppException.class,
                () -> authService.login("student@library.edu", "MemberPass123!", "ADMIN"));
        assertEquals(403, ex.getStatusCode());
    }

    @Test
    void wrongPasswordIsRejectedWith401() {
        AppException ex = assertThrows(AppException.class,
                () -> authService.login("student@library.edu", "WrongPass", "MEMBER"));
        assertEquals(401, ex.getStatusCode());
    }

    @Test
    void suspendedAccountIsRejectedWith403() {
        AppException ex = assertThrows(AppException.class,
                () -> authService.login("suspended@library.edu", "MemberPass123!", "MEMBER"));
        assertEquals(403, ex.getStatusCode());
    }
}
