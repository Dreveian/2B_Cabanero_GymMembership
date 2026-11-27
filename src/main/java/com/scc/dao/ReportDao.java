package com.scc.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Read-only summary queries. Each row is returned as an array for table display. */
public class ReportDao {

    public List<Object[]> membersByStatus() {
        return query("SELECT status, COUNT(*) FROM members GROUP BY status ORDER BY status");
    }

    public List<Object[]> revenueByPlan() {
        return query("SELECT COALESCE(mp.plan_name, 'No plan'), COUNT(*), printf('%.2f', SUM(p.amount)) "
                + "FROM payments p "
                + "LEFT JOIN subscriptions s ON s.payment_id = p.payment_id "
                + "LEFT JOIN membership_plans mp ON mp.plan_id = s.plan_id "
                + "GROUP BY mp.plan_name ORDER BY SUM(p.amount) DESC");
    }

    public List<Object[]> totals() {
        return query("SELECT (SELECT COUNT(*) FROM payments), "
                + "(SELECT printf('%.2f', COALESCE(SUM(amount), 0)) FROM payments), "
                + "(SELECT COUNT(*) FROM attendance WHERE date(check_in) = date('now','localtime'))");
    }

    private List<Object[]> query(String sql) {
        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int columns = rs.getMetaData().getColumnCount();
            while (rs.next()) {
                Object[] row = new Object[columns];
                for (int i = 0; i < columns; i++) row[i] = rs.getString(i + 1);
                rows.add(row);
            }
        } catch (SQLException e) {
            System.err.println("Report failed: " + e.getMessage());
        }
        return rows;
    }
}