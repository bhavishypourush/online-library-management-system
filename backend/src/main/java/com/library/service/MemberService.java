package com.library.service;

import com.library.dao.NotificationDao;
import com.library.dao.UserDao;
import com.library.model.User;
import com.library.util.AppException;
import com.library.util.PasswordUtil;
import com.library.util.ValidationUtil;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MemberService {
    private final UserDao userDao;
    private final NotificationDao notificationDao;

    public MemberService() {
        this(new UserDao(), new NotificationDao());
    }

    public MemberService(UserDao userDao, NotificationDao notificationDao) {
        this.userDao = userDao;
        this.notificationDao = notificationDao;
    }

    public Map<String, Object> listMembers(String query, String status, int page, int size) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(100, Math.max(1, size));
        int offset = (safePage - 1) * safeSize;
        try {
            List<User> items = userDao.findMembers(query, status, safeSize, offset);
            long total = userDao.countMembers(query, status);
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("items", items);
            res.put("total", total);
            res.put("page", safePage);
            res.put("size", safeSize);
            return res;
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to load members");
        }
    }

    public User getMember(long id) {
        try {
            User user = userDao.findById(id)
                    .orElseThrow(() -> new AppException(404, "Member not found"));
            if (!"MEMBER".equals(user.getRole())) {
                throw new AppException(404, "Member not found");
            }
            return user;
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to load member");
        }
    }

    public User createMember(String fullName, String email, String password, String membershipCode, String phone, String department) {
        String validName = ValidationUtil.requireNonBlank(fullName, "Full name");
        String validEmail = ValidationUtil.requireValidEmail(email);
        String validPassword = ValidationUtil.requireNonBlank(password, "Password");
        if (validPassword.length() < 6) {
            throw new AppException(400, "Password must be at least 6 characters");
        }
        String validCode = ValidationUtil.requireNonBlank(membershipCode, "Membership code").toUpperCase();

        try {
            if (userDao.existsByEmailExcludingId(validEmail, 0L)) {
                throw new AppException(409, "Email is already registered");
            }
            if (userDao.existsByMembershipCodeExcludingId(validCode, 0L)) {
                throw new AppException(409, "Membership code is already in use");
            }

            User member = new User();
            member.setFullName(validName);
            member.setEmail(validEmail);
            member.setPasswordHash(PasswordUtil.hash(validPassword));
            member.setRole("MEMBER");
            member.setMembershipCode(validCode);
            member.setPhone(phone != null ? phone.trim() : null);
            member.setDepartment(department != null ? department.trim() : null);
            member.setStatus("ACTIVE");

            User created = userDao.createUser(member);
            notificationDao.createStandalone(
                    created.getId(),
                    "Welcome to the Library",
                    "Your library member account (" + validCode + ") is now active.",
                    "ACCOUNT",
                    null
            );
            return created;
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to create member");
        }
    }

    public User updateMember(long id, String fullName, String email, String membershipCode, String phone, String department, String status) {
        String validName = ValidationUtil.requireNonBlank(fullName, "Full name");
        String validEmail = ValidationUtil.requireValidEmail(email);
        String validCode = ValidationUtil.requireNonBlank(membershipCode, "Membership code").toUpperCase();
        String validStatus = ValidationUtil.requireNonBlank(status, "Status").toUpperCase();
        if (!"ACTIVE".equals(validStatus) && !"SUSPENDED".equals(validStatus)) {
            throw new AppException(400, "Status must be ACTIVE or SUSPENDED");
        }

        try {
            User existing = getMember(id);
            if (userDao.existsByEmailExcludingId(validEmail, id)) {
                throw new AppException(409, "Email is already registered to another user");
            }
            if (userDao.existsByMembershipCodeExcludingId(validCode, id)) {
                throw new AppException(409, "Membership code is already in use");
            }

            boolean statusChanged = !validStatus.equals(existing.getStatus());
            existing.setFullName(validName);
            existing.setEmail(validEmail);
            existing.setMembershipCode(validCode);
            existing.setPhone(phone != null ? phone.trim() : null);
            existing.setDepartment(department != null ? department.trim() : null);
            existing.setStatus(validStatus);

            userDao.updateMember(existing);

            if (statusChanged) {
                notificationDao.createStandalone(
                        existing.getId(),
                        "Account Status Updated",
                        "Your library account status was changed to " + validStatus + ".",
                        "ACCOUNT",
                        null
                );
            }
            return existing;
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to update member");
        }
    }

    public User updateOwnProfile(long memberId, String fullName, String phone, String department) {
        String validName = ValidationUtil.requireNonBlank(fullName, "Full name");
        try {
            User existing = getMember(memberId);
            String cleanPhone = phone != null ? phone.trim() : null;
            String cleanDept = department != null ? department.trim() : null;
            userDao.updateMemberProfile(memberId, validName, cleanPhone, cleanDept);
            existing.setFullName(validName);
            existing.setPhone(cleanPhone);
            existing.setDepartment(cleanDept);
            return existing;
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to update profile");
        }
    }
}
