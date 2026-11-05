package com.scc.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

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
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP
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

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute(createUsers);
            stmt.execute(createMembers);
            stmt.execute(createPayments);
            stmt.execute(createActivityLogs);

            System.out.println("-> Database initialized.");
        } catch (SQLException e) {
            System.err.println("Database initialization failed: " + e.getMessage());
            System.exit(1);
        }
    }
}