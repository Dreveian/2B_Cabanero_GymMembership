package com.scc.dao;

import com.scc.model.Attendance;
import com.scc.model.Member;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AttendanceDao {
    private final ActivityLogDao logDao;

    public AttendanceDao(ActivityLogDao logDao) {
        this.logDao = logDao;
    }

    // True if today is inside one of the member's paid subscription periods
    public boolean hasValidSubscription(int memberId) {
        String sql = "SELECT COUNT(*) AS total FROM subscriptions WHERE member_id = ? "
                + "AND date('now','localtime') BETWEEN start_date AND end_date";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt("total") > 0;
            }
        } catch (SQLException e) {
            System.err.println("Subscription check failed: " + e.getMessage());
            return false;
        }
    }

    // Fails (returns false) if the member is still checked in
    public boolean checkIn(int actorId, Member member) {
        String sql = "INSERT INTO attendance(member_id, user_id) SELECT ?, ? WHERE NOT EXISTS "
                + "(SELECT 1 FROM attendance WHERE member_id = ? AND check_out IS NULL)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, member.memberId());
            ps.setInt(2, actorId);
            ps.setInt(3, member.memberId());
            if (ps.executeUpdate() == 0) return false;

            logDao.logAction(actorId, "MEMBER_CHECK_IN",
                    String.format("Checked in %s (ID: %d)", member.fullname(), member.memberId()));
            return true;
        } catch (SQLException e) {
            System.err.println("Check-in failed: " + e.getMessage());
            return false;
        }
    }

    public boolean checkOut(int actorId, Member member) {
        String sql = "UPDATE attendance SET check_out = datetime('now','localtime') "
                + "WHERE member_id = ? AND check_out IS NULL";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, member.memberId());
            if (ps.executeUpdate() == 0) return false;

            logDao.logAction(actorId, "MEMBER_CHECK_OUT",
                    String.format("Checked out %s (ID: %d)", member.fullname(), member.memberId()));
            return true;
        } catch (SQLException e) {
            System.err.println("Check-out failed: " + e.getMessage());
            return false;
        }
    }

    public List<Attendance> getAll() {
        return query("", null);
    }

    public List<Attendance> getByTrainer(int trainerId) {
        return query(" WHERE a.member_id IN (SELECT member_id FROM trainer_assignments WHERE trainer_id = ?)",
                trainerId);
    }

    // "where" is only ever a hard-coded literal from this class; the value is parameterized
    private List<Attendance> query(String where, Integer value) {
        String sql = "SELECT a.attendance_id, a.member_id, m.fullname, a.check_in, a.check_out "
                + "FROM attendance a JOIN members m ON m.member_id = a.member_id"
                + where + " ORDER BY a.attendance_id DESC";
        List<Attendance> records = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (value != null) ps.setInt(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    records.add(new Attendance(
                            rs.getInt("attendance_id"),
                            rs.getInt("member_id"),
                            rs.getString("fullname"),
                            rs.getString("check_in"),
                            rs.getString("check_out")));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error loading attendance: " + e.getMessage());
        }
        return records;
    }
}