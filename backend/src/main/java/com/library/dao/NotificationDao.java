package com.library.dao;

import com.library.config.DatabaseConfig;
import com.library.model.Notification;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class NotificationDao {

    public void create(Connection conn, long userId, String title, String message, String type, Long relatedTxId) throws SQLException {
        String sql = "INSERT INTO notifications (user_id, title, message, type, is_read, related_transaction_id) "
                   + "VALUES (?, ?, ?, ?, FALSE, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, title);
            ps.setString(3, message);
            ps.setString(4, type);
            if (relatedTxId != null) ps.setLong(5, relatedTxId);
            else ps.setNull(5, Types.BIGINT);
            ps.executeUpdate();
        }
    }

    public void createStandalone(long userId, String title, String message, String type, Long relatedTxId) throws SQLException {
        try (Connection conn = DatabaseConfig.getConnection()) {
            create(conn, userId, title, message, type, relatedTxId);
        }
    }

    public List<Notification> findByUser(long userId, int limit) throws SQLException {
        String sql = "SELECT id, user_id, title, message, type, is_read, related_transaction_id, created_at "
                   + "FROM notifications WHERE user_id = ? ORDER BY created_at DESC LIMIT ?";
        List<Notification> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<Notification> findAllForAdmin(int limit) throws SQLException {
        String sql = "SELECT id, user_id, title, message, type, is_read, related_transaction_id, created_at "
                   + "FROM notifications ORDER BY created_at DESC LIMIT ?";
        List<Notification> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public long countUnreadByUser(long userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    public boolean markReadForUser(long notificationId, long userId) throws SQLException {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE id = ? AND user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, notificationId);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean markReadAdmin(long notificationId) throws SQLException {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, notificationId);
            return ps.executeUpdate() > 0;
        }
    }

    public void markAllReadForUser(long userId) throws SQLException {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE user_id = ? AND is_read = FALSE";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        }
    }

    public void markAllReadAdmin() throws SQLException {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE is_read = FALSE";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }

    private Notification mapRow(ResultSet rs) throws SQLException {
        Notification n = new Notification();
        n.setId(rs.getLong("id"));
        n.setUserId(rs.getLong("user_id"));
        n.setTitle(rs.getString("title"));
        n.setMessage(rs.getString("message"));
        n.setType(rs.getString("type"));
        n.setRead(rs.getBoolean("is_read"));
        long txId = rs.getLong("related_transaction_id");
        n.setRelatedTransactionId(rs.wasNull() ? null : txId);
        Timestamp c = rs.getTimestamp("created_at");
        if (c != null) n.setCreatedAt(c.toInstant());
        return n;
    }
}
