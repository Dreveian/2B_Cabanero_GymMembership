package com.scc.dao;

import com.scc.model.ActivityLog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ActivityLogDao {

    public void logAction(int userId, String actionType, String description) {
        String sql = "INSERT INTO activity_logs (user_id, action_type, description) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, actionType);
            ps.setString(3, description);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("Failed to write log: " + e.getMessage());
        }
    }

    public List<String> getActionTypes() {
        List<String> types = new ArrayList<>();
        String sql = "SELECT DISTINCT action_type FROM activity_logs ORDER BY action_type";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                types.add(rs.getString("action_type"));
            }
        } catch (SQLException e) {
            System.out.println("Failed to read action types: " + e.getMessage());
        }
        return types;
    }

    // actionType = null -> all logs
    public List<ActivityLog> getLogs(String actionType) {
        return query(actionType == null ? "" : " WHERE a.action_type = ?", actionType);
    }

    public List<ActivityLog> getLogsByUserId(int userId) {
        return query(" WHERE a.user_id = ?", userId);
    }

    // "where" is only ever a hard-coded literal from this class; the value is parameterized
    private List<ActivityLog> query(String where, Object value) {
        List<ActivityLog> logs = new ArrayList<>();
        String sql = "SELECT a.id, a.user_id, u.username, a.action_type, a.description, a.timestamp "
                + "FROM activity_logs a LEFT JOIN users u ON u.user_id = a.user_id"
                + where + " ORDER BY a.id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (value instanceof Integer id) ps.setInt(1, id);
            else if (value instanceof String text) ps.setString(1, text);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    logs.add(new ActivityLog(
                            rs.getInt("id"),
                            rs.getInt("user_id"),
                            rs.getString("username"),
                            rs.getString("action_type"),
                            rs.getString("description"),
                            rs.getString("timestamp")
                    ));
                }
            }
        } catch (SQLException e) {
            System.out.println("Failed to read logs: " + e.getMessage());
        }
        return logs;
    }
}