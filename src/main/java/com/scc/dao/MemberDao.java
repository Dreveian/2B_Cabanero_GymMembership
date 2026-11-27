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
                logDao.logAction(actorId, "MEMBER_ADDED",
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

            logDao.logAction(actorId, "MEMBER_STATUS_UPDATED",
                    String.format("Updated Member #%d (%s) status from %s to %s",
                            memberId, member.fullname(), member.status(), newStatus));
            return true;
        } catch (SQLException e) {
            System.err.println("Update failed: " + e.getMessage());
            return false;
        }
    }

    public boolean updateInfo(int actorId, int memberId, String fullname, String contact) {
        String sql = "UPDATE members SET fullname = ?, contact = ? WHERE member_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, fullname);
            pstmt.setString(2, contact);
            pstmt.setInt(3, memberId);
            if (pstmt.executeUpdate() == 0) return false;

            logDao.logAction(actorId, "MEMBER_UPDATED",
                    String.format("Updated Member #%d: name %s, contact %s", memberId, fullname, contact));
            return true;
        } catch (SQLException e) {
            System.err.println("Update failed: " + e.getMessage());
            return false;
        }
    }

    // Members with payment records cannot be deleted, so that payment history is kept
    public boolean deleteMember(int actorId, int memberId) {
        Member member = findById(memberId);
        if (member == null) return false;

        String sql = "DELETE FROM members WHERE member_id = ? "
                + "AND NOT EXISTS (SELECT 1 FROM payments WHERE member_id = ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, memberId);
            pstmt.setInt(2, memberId);
            if (pstmt.executeUpdate() == 0) return false;

            logDao.logAction(actorId, "MEMBER_DELETED",
                    String.format("Deleted Member #%d (%s)", memberId, member.fullname()));
            return true;
        } catch (SQLException e) {
            System.err.println("Delete failed: " + e.getMessage());
            return false;
        }
    }

    // Sets ACTIVE members to EXPIRED once their latest subscription has ended
    public int expireOverdue(int actorId) {
        String sql = "UPDATE members SET status = 'EXPIRED' WHERE status = 'ACTIVE' AND member_id IN "
                + "(SELECT member_id FROM subscriptions GROUP BY member_id "
                + "HAVING MAX(end_date) < date('now','localtime'))";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            int count = pstmt.executeUpdate();
            if (count > 0) {
                logDao.logAction(actorId, "MEMBERS_EXPIRED",
                        String.format("%d member(s) marked EXPIRED", count));
            }
            return count;
        } catch (SQLException e) {
            System.err.println("Expiry check failed: " + e.getMessage());
            return 0;
        }
    }

    public boolean assignTrainer(int actorId, int memberId, int trainerId) {
        String sql = "INSERT INTO trainer_assignments(member_id, trainer_id) VALUES(?, ?) "
                + "ON CONFLICT(member_id) DO UPDATE SET trainer_id = excluded.trainer_id";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, memberId);
            pstmt.setInt(2, trainerId);
            if (pstmt.executeUpdate() == 0) return false;

            logDao.logAction(actorId, "TRAINER_ASSIGNED",
                    String.format("Assigned Trainer #%d to Member #%d", trainerId, memberId));
            return true;
        } catch (SQLException e) {
            System.err.println("Assignment failed: " + e.getMessage());
            return false;
        }
    }

    public List<Member> getMembersByTrainer(int trainerId) {
        String sql = "SELECT m.member_id, m.fullname, m.contact, m.status, m.created_at FROM members m "
                + "JOIN trainer_assignments t ON t.member_id = m.member_id "
                + "WHERE t.trainer_id = ? ORDER BY m.member_id";
        List<Member> members = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, trainerId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) members.add(mapMember(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error loading members: " + e.getMessage());
        }
        return members;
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