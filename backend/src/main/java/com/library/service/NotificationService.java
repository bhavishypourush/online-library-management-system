package com.library.service;

import com.library.dao.NotificationDao;
import com.library.model.Notification;
import com.library.util.AppException;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class NotificationService {
    private final NotificationDao notificationDao;

    public NotificationService() {
        this(new NotificationDao());
    }

    public NotificationService(NotificationDao notificationDao) {
        this.notificationDao = notificationDao;
    }

    public Map<String, Object> getMemberNotifications(long memberId) {
        try {
            List<Notification> items = notificationDao.findByUser(memberId, 50);
            long unreadCount = notificationDao.countUnreadByUser(memberId);
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("items", items);
            res.put("unreadCount", unreadCount);
            return res;
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to load notifications");
        }
    }

    public Map<String, Object> getAdminNotifications() {
        try {
            List<Notification> items = notificationDao.findAllForAdmin(50);
            long unreadCount = items.stream().filter(n -> !n.isRead()).count();
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("items", items);
            res.put("unreadCount", unreadCount);
            return res;
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to load notifications");
        }
    }

    public void markReadForMember(long notificationId, long memberId) {
        try {
            boolean updated = notificationDao.markReadForUser(notificationId, memberId);
            if (!updated) {
                throw new AppException(404, "Notification not found");
            }
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to update notification");
        }
    }

    public void markReadForAdmin(long notificationId) {
        try {
            boolean updated = notificationDao.markReadAdmin(notificationId);
            if (!updated) {
                throw new AppException(404, "Notification not found");
            }
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to update notification");
        }
    }

    public void markAllReadForMember(long memberId) {
        try {
            notificationDao.markAllReadForUser(memberId);
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to mark notifications as read");
        }
    }

    public void markAllReadForAdmin() {
        try {
            notificationDao.markAllReadAdmin();
        } catch (SQLException ex) {
            throw new AppException(500, "Failed to mark notifications as read");
        }
    }
}
