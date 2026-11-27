package com.scc.dao;

import com.scc.model.User;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserDao {
    private final ActivityLogDao logDao;

    public UserDao(ActivityLogDao logDao) {
        this.logDao = logDao;
        try (Connection conn = DatabaseConnection.getConnection()) {
            defaultAdminGenerator(conn);
        } catch (SQLException e) {
            System.err.println("Error seeding default admin: " + e.getMessage());
        }
    }

    public void defaultAdminGenerator(Connection conn) {
        String checkSql = "SELECT COUNT(*) FROM users WHERE role = ?";
        String insertSql = "INSERT INTO users(username, password, fullname, role, status) VALUES(?,?,?,?,?)";

        try (PreparedStatement check = conn.prepareStatement(checkSql)) {
            check.setString(1, "ADMIN");
            try (ResultSet rs = check.executeQuery()) {
                if (!rs.next() || rs.getInt(1) > 0) return;
            }
            try (PreparedStatement ins = conn.prepareStatement(insertSql)) {
                ins.setString(1, "admin");
                ins.setString(2, "admin1");
                ins.setString(3, "admin");
                ins.setString(4, "ADMIN");
                ins.setString(5, "APPROVED");
                ins.executeUpdate();
            }
            System.out.println("-> Default Admin created");
        } catch (SQLException e) {
            System.err.println("Error seeding default admin: " + e.getMessage());
        }
    }

    public boolean registerUser(String fullname, String username, String password, String role) {
        String sql = "INSERT INTO users(username, password, fullname, role, status) VALUES(?,?,?,?, 'PENDING')";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, username);
            pstmt.setString(2, password);
            pstmt.setString(3, fullname);
            pstmt.setString(4, role.toUpperCase());
            pstmt.executeUpdate();
            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) {
                    logDao.logAction(keys.getInt(1), "USER_REGISTERED",
                            String.format("User %s registered as %s (PENDING)", username, role));
                }
            }
            System.out.println("\n-> Successful Registration, Waiting for Approval!");
            return true;
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE")) {
                System.err.println("Failed: username already taken.");
            } else {
                System.err.println("Failed: " + e.getMessage());
            }
            return false;
        }
    }

    // Admin adds a user directly (auto-APPROVED) - logged in audit trail
    public boolean addUser(int adminId, String fullname, String username, String password, String role) {
        String sql = "INSERT INTO users(username, password, fullname, role, status) VALUES(?,?,?,?, 'APPROVED')";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, username);
            pstmt.setString(2, password);
            pstmt.setString(3, fullname);
            pstmt.setString(4, role.toUpperCase());
            if (pstmt.executeUpdate() == 0) return false;

            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                int newId = keys.next() ? keys.getInt(1) : 0;
                logDao.logAction(adminId, "USER_ADDED",
                        String.format("Admin %d added User %d (%s) with role %s", adminId, newId, username, role));
            }
            return true;
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE")) {
                System.err.println("Failed: username already taken.");
            } else {
                System.err.println("Failed: " + e.getMessage());
            }
            return false;
        }
    }

    public User login(String username, String password) {
        String sql = "SELECT user_id, username, password, fullname, role, status, created_at "
                + "FROM users WHERE username = ? AND password = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username);
            pstmt.setString(2, password);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String status = rs.getString("status");
                    if ("PENDING".equalsIgnoreCase(status)) {
                        System.out.println("-> Account is pending, Waiting for Approval");
                        return null;
                    }
                    if ("REJECTED".equalsIgnoreCase(status)) {
                        System.out.println("-> Account was rejected. Contact the administrator.");
                        return null;
                    }
                    return mapUser(rs);
                } else {
                    System.out.println(" -> Invalid username or password");
                }
            }
        } catch (SQLException e) {
            System.err.println("Error during login " + e.getMessage());
        }
        return null;
    }

    // ---------- Manage Users ----------

    // status = null -> all users; or "PENDING" / "APPROVED" / "REJECTED"
    public List<User> getUsers(String status) {
        String base = "SELECT user_id, username, password, fullname, role, status, created_at FROM users";
        String sql = (status == null) ? base + " ORDER BY user_id"
                : base + " WHERE status = ? ORDER BY user_id";
        List<User> users = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            if (status != null) pstmt.setString(1, status);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) users.add(mapUser(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error loading users: " + e.getMessage());
        }
        return users;
    }

    public User findById(int userId) {
        String sql = "SELECT user_id, username, password, fullname, role, status, created_at "
                + "FROM users WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return mapUser(rs);
            }
        } catch (SQLException e) {
            System.err.println("Error finding user: " + e.getMessage());
        }
        return null;
    }

    // ---------- Account Management (mandatory log #2) ----------

    public boolean approveUser(int adminId, int userId) {
        User target = findById(userId);
        if (target == null) return false;
        if (!updateColumn("status", userId, "APPROVED")) return false;

        logDao.logAction(adminId, "USER_APPROVED",
                String.format("Admin %d approved User %d (%s)", adminId, userId, target.username()));
        return true;
    }

    public boolean rejectUser(int adminId, int userId) {
        User target = findById(userId);
        if (target == null) return false;
        if (!updateColumn("status", userId, "REJECTED")) return false;

        logDao.logAction(adminId, "USER_REJECTED",
                String.format("Admin %d rejected User %d (%s)", adminId, userId, target.username()));
        return true;
    }

    public boolean updateUserRole(int adminId, int userId, String role) {
        User target = findById(userId);
        if (target == null) return false;
        if (!updateColumn("role", userId, role)) return false;

        logDao.logAction(adminId, "ROLE_CHANGED",
                String.format("Admin %d changed User %d (%s) role from %s to %s",
                        adminId, userId, target.username(), target.role(), role));
        return true;
    }

    public boolean updateUserStatus(int adminId, int userId, String status) {
        User target = findById(userId);
        if (target == null) return false;
        if (!updateColumn("status", userId, status)) return false;

        logDao.logAction(adminId, "STATUS_CHANGED",
                String.format("Admin %d changed User %d (%s) status from %s to %s",
                        adminId, userId, target.username(), target.status(), status));
        return true;
    }

    // column is only ever passed as a hard-coded literal from this class; values are parameterized
    private boolean updateColumn(String column, int userId, String value) {
        String sql = "UPDATE users SET " + column + " = ? WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, value);
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Update failed: " + e.getMessage());
            return false;
        }
    }

    private User mapUser(ResultSet rs) throws SQLException {
        return new User(
                rs.getInt("user_id"),
                rs.getString("username"),
                rs.getString("password"),
                rs.getString("fullname"),
                rs.getString("role"),
                rs.getString("status"),
                rs.getString("created_at")
        );
    }
}