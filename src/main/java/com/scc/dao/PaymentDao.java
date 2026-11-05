package com.scc.dao;

import com.scc.model.Member;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class PaymentDao {
    private final ActivityLogDao logDao;
    private final MemberDao memberDao;

    public PaymentDao(ActivityLogDao logDao, MemberDao memberDao) {
        this.logDao = logDao;
        this.memberDao = memberDao;
    }

    // Core business process (mandatory log #3): payment / renewal
    public boolean processPayment(int actorId, int memberId, double amount) {
        Member member = memberDao.findById(memberId);
        if (member == null) return false;

        String sql = "INSERT INTO payments(member_id, user_id, amount) VALUES(?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, memberId);
            pstmt.setInt(2, actorId);
            pstmt.setDouble(3, amount);
            if (pstmt.executeUpdate() == 0) return false;

            logDao.log(actorId, "PAYMENT_PROCESSED",
                    String.format("Processed payment for Member %s (ID: %d) - Total: P%.2f",
                            member.fullname(), memberId, amount));
            return true;
        } catch (SQLException e) {
            System.err.println("Payment failed: " + e.getMessage());
            return false;
        }
    }
}