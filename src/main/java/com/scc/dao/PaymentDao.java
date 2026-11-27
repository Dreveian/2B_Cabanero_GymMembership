package com.scc.dao;

import com.scc.model.Member;
import com.scc.model.MembershipPlan;
import com.scc.model.Payment;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PaymentDao {
    private final ActivityLogDao logDao;

    public PaymentDao(ActivityLogDao logDao) {
        this.logDao = logDao;
    }

    public static double computeTotal(MembershipPlan plan, int quantity) {
        return Math.round(plan.price() * quantity * 100) / 100.0;
    }

    /**
     * Core business process: saves the payment, creates the subscription and activates the member.
     * All three succeed together or none of them (transaction).
     * Returns the covered period as "start to end", or null if it failed.
     */
    public String processPayment(int actorId, Member member, MembershipPlan plan, int quantity) {
        double total = computeTotal(plan, quantity);
        int paymentId;
        LocalDate start;
        LocalDate end;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // An early renewal starts the day after the current subscription ends
                start = LocalDate.now();
                LocalDate lastEnd = findLatestEndDate(conn, member.memberId());
                if (lastEnd != null && !lastEnd.isBefore(start)) start = lastEnd.plusDays(1);
                end = start.plusDays((long) plan.durationDays() * quantity - 1);

                String paymentSql = "INSERT INTO payments(member_id, user_id, amount) VALUES(?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(paymentSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, member.memberId());
                    ps.setInt(2, actorId);
                    ps.setDouble(3, total);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("No payment ID returned");
                        paymentId = keys.getInt(1);
                    }
                }

                String subSql = "INSERT INTO subscriptions(member_id, plan_id, payment_id, start_date, end_date) "
                        + "VALUES(?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(subSql)) {
                    ps.setInt(1, member.memberId());
                    ps.setInt(2, plan.planId());
                    ps.setInt(3, paymentId);
                    ps.setString(4, start.toString());
                    ps.setString(5, end.toString());
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE members SET status = 'ACTIVE' WHERE member_id = ?")) {
                    ps.setInt(1, member.memberId());
                    ps.executeUpdate();
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.err.println("Payment failed: " + e.getMessage());
            return null;
        }

        // Logged after the transaction connection is closed
        logDao.logAction(actorId, "PAYMENT_PROCESSED",
                String.format("Payment #%d: %s x%d for %s (ID: %d) - P%.2f", paymentId,
                        plan.planName(), quantity, member.fullname(), member.memberId(), total));
        return start + " to " + end;
    }

    private LocalDate findLatestEndDate(Connection conn, int memberId) throws SQLException {
        String sql = "SELECT MAX(end_date) AS last_end FROM subscriptions WHERE member_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                String value = rs.next() ? rs.getString("last_end") : null;
                return value == null ? null : LocalDate.parse(value);
            }
        }
    }

    public List<Payment> getPayments() {
        String sql = "SELECT p.payment_id, m.fullname, mp.plan_name, p.amount, s.start_date, s.end_date, "
                + "p.payment_date, u.username FROM payments p "
                + "JOIN members m ON m.member_id = p.member_id "
                + "JOIN users u ON u.user_id = p.user_id "
                + "LEFT JOIN subscriptions s ON s.payment_id = p.payment_id "
                + "LEFT JOIN membership_plans mp ON mp.plan_id = s.plan_id "
                + "ORDER BY p.payment_id DESC";
        List<Payment> payments = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                payments.add(new Payment(
                        rs.getInt("payment_id"),
                        rs.getString("fullname"),
                        rs.getString("plan_name"),
                        rs.getDouble("amount"),
                        rs.getString("start_date"),
                        rs.getString("end_date"),
                        rs.getString("payment_date"),
                        rs.getString("username")));
            }
        } catch (SQLException e) {
            System.err.println("Error loading payments: " + e.getMessage());
        }
        return payments;
    }
}