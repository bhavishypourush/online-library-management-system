package com.library.service;

import com.library.dao.NotificationDao;
import com.library.dao.UserDao;
import com.library.model.User;
import com.library.util.AppException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MemberServiceTest {
    private MemberService memberService;
    private Map<Long, User> store;

    @BeforeEach
    void setUp() {
        store = new HashMap<>();
        User existing = new User();
        existing.setId(10L);
        existing.setFullName("Aarav Sharma");
        existing.setEmail("aarav@college.edu");
        existing.setRole("MEMBER");
        existing.setMembershipCode("LIB-101");
        existing.setStatus("ACTIVE");
        store.put(10L, existing);

        UserDao stubUserDao = new UserDao() {
            @Override
            public Optional<User> findById(long id) {
                return Optional.ofNullable(store.get(id));
            }

            @Override
            public boolean existsByEmailExcludingId(String email, long excludeId) {
                return store.values().stream().anyMatch(u -> u.getEmail().equalsIgnoreCase(email) && u.getId() != excludeId);
            }

            @Override
            public boolean existsByMembershipCodeExcludingId(String code, long excludeId) {
                return store.values().stream().anyMatch(u -> code.equalsIgnoreCase(u.getMembershipCode()) && u.getId() != excludeId);
            }

            @Override
            public User createUser(User user) {
                user.setId(11L);
                store.put(11L, user);
                return user;
            }

            @Override
            public void updateMemberProfile(long id, String fullName, String phone, String department) {
                User u = store.get(id);
                u.setFullName(fullName);
                u.setPhone(phone);
                u.setDepartment(department);
            }
        };

        NotificationDao stubNotifDao = new NotificationDao() {
            @Override
            public void createStandalone(long userId, String title, String message, String type, Long relatedTxId) {
            }

            @Override
            public void create(Connection conn, long userId, String title, String message, String type, Long relatedTxId) {
            }
        };

        memberService = new MemberService(stubUserDao, stubNotifDao);
    }

    @Test
    void createMemberRejectsDuplicateEmail() {
        AppException ex = assertThrows(AppException.class, () ->
                memberService.createMember("New User", "aarav@college.edu", "Secret123", "LIB-102", "9999999999", "CSE"));
        assertEquals(409, ex.getStatusCode());
    }

    @Test
    void createMemberRejectsDuplicateMembershipCode() {
        AppException ex = assertThrows(AppException.class, () ->
                memberService.createMember("New User", "new@college.edu", "Secret123", "LIB-101", "9999999999", "CSE"));
        assertEquals(409, ex.getStatusCode());
    }

    @Test
    void updateOwnProfileUpdatesOnlyPermittedFields() {
        User updated = memberService.updateOwnProfile(10L, "Aarav S.", "9876543210", "ECE");
        assertEquals("Aarav S.", updated.getFullName());
        assertEquals("ECE", updated.getDepartment());
        assertEquals("MEMBER", updated.getRole());
        assertEquals("ACTIVE", updated.getStatus());
    }
}
