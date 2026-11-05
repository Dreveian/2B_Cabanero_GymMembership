package com.scc.dao;

import com.scc.model.Member;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MemberDao {
    private final ActivityLogDao logDao;

    public MemberDao(ActivityLogDao logDao) {
        this.logDao = logDao;
    }

    public boolean addMember(int actorId, String fullname, String contact) {
        String sql = "INSERT INTO members(fullname, contact) VALUES(?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, fullname);
            pstmt.setString(2, contact);
            if (pstmt.executeUpdate() == 0) return false;

            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                int id = keys.next() ? keys.getInt(1) : 0;
                logDao.log(actorId, "MEMBER_ADDED",
                        String.format("Added Member %s (ID: %d) with status ACTIVE.", fullname, id));
            }
            return true;
        } catch (SQLException e) {
            System.err.println("Failed to add member: " + e.getMessage());
            return false;
        }
    }

    public List<Member> getMembers(String status) {
        String base = "SELECT member_id, fullname, contact, status, created_at FROM members";
        String sql = (status == null) ? base + " ORDER BY member_id"
                : base + " WHERE status = ? ORDER BY member_id";
        List<Member> members = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            if (status != null) pstmt.setString(1, status);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) members.add(mapMember(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error loading members: " + e.getMessage());
        }
        return members;
    }

    public Member findById(int memberId) {
        String sql = "SELECT member_id, fullname, contact, status, created_at FROM members WHERE member_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, memberId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return mapMember(rs);
            }
        } catch (SQLException e) {
            System.err.println("Error finding member: " + e.getMessage());
        }
        return null;
    }

    // Lifecycle / state change (mandatory log #4)
    public boolean updateStatus(int actorId, int memberId, String newStatus) {
        Member member = findById(memberId);
        if (member == null) return false;

        String sql = "UPDATE members SET status = ? WHERE member_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, newStatus);
            pstmt.setInt(2, memberId);
            if (pstmt.executeUpdate() == 0) return false;

            logDao.log(actorId, "MEMBER_STATUS_UPDATED",
                    String.format("Updated Member #%d (%s) status from %s to %s",
                            memberId, member.fullname(), member.status(), newStatus));
            return true;
        } catch (SQLException e) {
            System.err.println("Update failed: " + e.getMessage());
            return false;
        }
    }

    private Member mapMember(ResultSet rs) throws SQLException {
        return new Member(
                rs.getInt("member_id"),
                rs.getString("fullname"),
                rs.getString("contact"),
                rs.getString("status"),
                rs.getString("created_at"));
    }
}