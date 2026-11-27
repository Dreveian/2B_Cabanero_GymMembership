package com.scc.dao;

import com.scc.model.MembershipPlan;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MembershipPlanDao {
    private static final String SELECT =
            "SELECT plan_id, plan_name, price, duration_days, status FROM membership_plans";
    private final ActivityLogDao logDao;

    public MembershipPlanDao(ActivityLogDao logDao) {
        this.logDao = logDao;
    }

    public boolean addPlan(int actorId, String name, double price, int days) {
        String sql = "INSERT INTO membership_plans(plan_name, price, duration_days) VALUES(?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, name);
            ps.setDouble(2, price);
            ps.setInt(3, days);
            if (ps.executeUpdate() == 0) return false;

            logDao.logAction(actorId, "PLAN_ADDED",
                    String.format("Added plan %s - P%.2f for %d day(s)", name, price, days));
            return true;
        } catch (SQLException e) {
            System.err.println("Failed to add plan (is the name already used?): " + e.getMessage());
            return false;
        }
    }

    // activeOnly = true -> only plans that can still be sold
    public List<MembershipPlan> getPlans(boolean activeOnly) {
        String sql = SELECT + (activeOnly ? " WHERE status = 'ACTIVE'" : "") + " ORDER BY plan_id";
        List<MembershipPlan> plans = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) plans.add(mapPlan(rs));
        } catch (SQLException e) {
            System.err.println("Error loading plans: " + e.getMessage());
        }
        return plans;
    }

    public MembershipPlan findById(int planId) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT + " WHERE plan_id = ?")) {

            ps.setInt(1, planId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapPlan(rs);
            }
        } catch (SQLException e) {
            System.err.println("Error finding plan: " + e.getMessage());
        }
        return null;
    }

    public boolean updatePlan(int actorId, int planId, double price, int days, String status) {
        String sql = "UPDATE membership_plans SET price = ?, duration_days = ?, status = ? WHERE plan_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDouble(1, price);
            ps.setInt(2, days);
            ps.setString(3, status);
            ps.setInt(4, planId);
            if (ps.executeUpdate() == 0) return false;

            logDao.logAction(actorId, "PLAN_UPDATED",
                    String.format("Updated plan #%d - P%.2f, %d day(s), %s", planId, price, days, status));
            return true;
        } catch (SQLException e) {
            System.err.println("Update failed: " + e.getMessage());
            return false;
        }
    }

    private MembershipPlan mapPlan(ResultSet rs) throws SQLException {
        return new MembershipPlan(
                rs.getInt("plan_id"),
                rs.getString("plan_name"),
                rs.getDouble("price"),
                rs.getInt("duration_days"),
                rs.getString("status"));
    }
}