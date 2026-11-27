package com.scc.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.PreparedStatement;

public class DatabaseInitializer {

    public static void initialize() {
        String createUsers = """
                CREATE TABLE IF NOT EXISTS users (
                    user_id    INTEGER PRIMARY KEY AUTOINCREMENT,
                    username   TEXT NOT NULL UNIQUE,
                    password   TEXT NOT NULL,
                    fullname   TEXT NOT NULL,
                    role       TEXT NOT NULL CHECK (role IN ('ADMIN', 'FRONT_DESK', 'TRAINER')),
                    status     TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
                    created_at TEXT DEFAULT (datetime('now','localtime'))
                );
                """;

        String createMembers = """
                CREATE TABLE IF NOT EXISTS members (
                    member_id  INTEGER PRIMARY KEY AUTOINCREMENT,
                    fullname   TEXT NOT NULL,
                    contact    TEXT NOT NULL,
                    status     TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'EXPIRED', 'CANCELLED')),
                    created_at TEXT DEFAULT (datetime('now','localtime'))
                );
                """;

        String createPayments = """
                CREATE TABLE IF NOT EXISTS payments (
                    payment_id   INTEGER PRIMARY KEY AUTOINCREMENT,
                    member_id    INTEGER NOT NULL,
                    user_id      INTEGER NOT NULL,
                    amount       REAL NOT NULL CHECK (amount > 0),
                    payment_date TEXT DEFAULT (datetime('now','localtime')),
                    FOREIGN KEY (member_id) REFERENCES members(member_id) ON DELETE CASCADE,
                    FOREIGN KEY (user_id)   REFERENCES users(user_id) ON DELETE CASCADE
                );
                """;

        // Deliverable 8: audit log table (user_id references users(user_id) ON DELETE CASCADE)
        String createActivityLogs = """
                CREATE TABLE IF NOT EXISTS activity_logs (
                    id          INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id     INTEGER NOT NULL,
                    action_type TEXT NOT NULL,
                    description TEXT NOT NULL,
                    timestamp   TEXT NOT NULL DEFAULT (datetime('now','localtime')),
                    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
                );
                """;

        String createPlans = """
                CREATE TABLE IF NOT EXISTS membership_plans (
                    plan_id       INTEGER PRIMARY KEY AUTOINCREMENT,
                    plan_name     TEXT NOT NULL UNIQUE COLLATE NOCASE,
                    price         REAL NOT NULL CHECK (price > 0),
                    duration_days INTEGER NOT NULL CHECK (duration_days > 0),
                    status        TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE'))
                );
                """;

        String createSubscriptions = """
                CREATE TABLE IF NOT EXISTS subscriptions (
                    subscription_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    member_id       INTEGER NOT NULL,
                    plan_id         INTEGER NOT NULL,
                    payment_id      INTEGER NOT NULL UNIQUE,
                    start_date      TEXT NOT NULL,
                    end_date        TEXT NOT NULL,
                    FOREIGN KEY (member_id)  REFERENCES members(member_id) ON DELETE CASCADE,
                    FOREIGN KEY (plan_id)    REFERENCES membership_plans(plan_id),
                    FOREIGN KEY (payment_id) REFERENCES payments(payment_id) ON DELETE CASCADE
                );
                """;

        String createAttendance = """
                CREATE TABLE IF NOT EXISTS attendance (
                    attendance_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    member_id     INTEGER NOT NULL,
                    user_id       INTEGER NOT NULL,
                    check_in      TEXT NOT NULL DEFAULT (datetime('now','localtime')),
                    check_out     TEXT,
                    FOREIGN KEY (member_id) REFERENCES members(member_id) ON DELETE CASCADE,
                    FOREIGN KEY (user_id)   REFERENCES users(user_id) ON DELETE CASCADE
                );
                """;

        String createAssignments = """
                CREATE TABLE IF NOT EXISTS trainer_assignments (
                    member_id  INTEGER PRIMARY KEY,
                    trainer_id INTEGER NOT NULL,
                    FOREIGN KEY (member_id)  REFERENCES members(member_id) ON DELETE CASCADE,
                    FOREIGN KEY (trainer_id) REFERENCES users(user_id) ON DELETE CASCADE
                );
                """;

        String[] tables = {createUsers, createMembers, createPayments, createActivityLogs,
                createPlans, createSubscriptions, createAttendance, createAssignments};

        try (Connection conn = DatabaseConnection.getConnection()) {
            for (String sql : tables) {
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.execute();
                }
            }

            System.out.println("-> Database initialized.");
        } catch (SQLException e) {
            System.err.println("Database initialization failed: " + e.getMessage());
            System.exit(1);
        }
    }
}