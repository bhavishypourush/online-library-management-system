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
        admin.setUsername("admin");
        admin.setFullName("Library Admin");
        admin.setEmail("admin@library.local");
        admin.setPasswordHash(PasswordUtil.hash("@123"));
        admin.setRole("ADMIN");
        admin.setStatus("ACTIVE");
        users.put(admin.getUsername(), admin);

        User member = new User();
        member.setId(2L);
        member.setUsername("member");
        member.setFullName("Demo Member");
        member.setEmail("member@library.local");
        member.setPasswordHash(PasswordUtil.hash("@123"));
        member.setRole("MEMBER");
        member.setStatus("ACTIVE");
        users.put(member.getUsername(), member);

        User suspended = new User();
        suspended.setId(3L);
        suspended.setUsername("suspended");
        suspended.setFullName("Suspended Member");
        suspended.setEmail("suspended@library.local");
        suspended.setPasswordHash(PasswordUtil.hash("@123"));
        suspended.setRole("MEMBER");
        suspended.setStatus("SUSPENDED");
        users.put(suspended.getUsername(), suspended);

        UserDao stubDao = new UserDao() {
            @Override
            public Optional<User> findByUsername(String username) {
                return Optional.ofNullable(users.get(username.toLowerCase()));
            }

            @Override
            public Optional<User> findById(long id) {
                return users.values().stream().filter(u -> u.getId() == id).findFirst();
            }
        };

        authService = new AuthService(stubDao);
    }

    @Test
    void adminCanLoginWithUsernameAndPassword() {
        User loggedIn = authService.login("admin", "@123", "ADMIN");
        assertEquals("ADMIN", loggedIn.getRole());
        assertEquals("admin", loggedIn.getUsername());
    }

    @Test
    void memberCanLoginWithUsernameAndPassword() {
        User loggedIn = authService.login("member", "@123", "MEMBER");
        assertEquals("MEMBER", loggedIn.getRole());
        assertEquals("member", loggedIn.getUsername());
    }

    @Test
    void adminCannotLoginThroughMemberPortal() {
        AppException ex = assertThrows(AppException.class,
                () -> authService.login("admin", "@123", "MEMBER"));
        assertEquals(403, ex.getStatusCode());
    }

    @Test
    void memberCannotLoginThroughAdminPortal() {
        AppException ex = assertThrows(AppException.class,
                () -> authService.login("member", "@123", "ADMIN"));
        assertEquals(403, ex.getStatusCode());
    }

    @Test
    void wrongPasswordIsRejectedWith401() {
        AppException ex = assertThrows(AppException.class,
                () -> authService.login("member", "WrongPass", "MEMBER"));
        assertEquals(401, ex.getStatusCode());
    }

    @Test
    void suspendedAccountIsRejectedWith403() {
        AppException ex = assertThrows(AppException.class,
                () -> authService.login("suspended", "@123", "MEMBER"));
        assertEquals(403, ex.getStatusCode());
    }
}
