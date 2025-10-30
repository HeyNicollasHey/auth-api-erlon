package com.example.api_erlon_auth.service;

import org.springframework.stereotype.Service;

import java.sql.*;
import java.time.LocalDateTime;
import com.example.api_erlon_auth.repository.Database;

@Service
public class LoginAttemptService {

    private static final int MAX_ATTEMPTS = 3;
    private static final int LOCK_MINUTES = 10;

    public boolean isBlocked(String email) throws SQLException {
        try (Connection conn = Database.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement(
                    "SELECT locked_until FROM login_attempts WHERE email = ?");
            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                Timestamp lockedUntil = rs.getTimestamp("locked_until");
                if (lockedUntil != null && lockedUntil.after(new Timestamp(System.currentTimeMillis()))) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void recordFailedAttempt(String email) throws Exception {
        try (Connection conn = Database.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement(
                    "SELECT attempts FROM login_attempts WHERE email = ?");
            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                int attempts = rs.getInt("attempts") + 1;
                if (attempts >= MAX_ATTEMPTS) {
                    PreparedStatement upd = conn.prepareStatement(
                            "UPDATE login_attempts SET attempts = ?, locked_until = ?, last_attempt = NOW() WHERE email = ?");
                    upd.setInt(1, attempts);
                    upd.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now().plusMinutes(LOCK_MINUTES)));
                    upd.setString(3, email);
                    upd.executeUpdate();
                } else {
                    PreparedStatement upd = conn.prepareStatement(
                            "UPDATE login_attempts SET attempts = ?, last_attempt = NOW() WHERE email = ?");
                    upd.setInt(1, attempts);
                    upd.setString(2, email);
                    upd.executeUpdate();
                }
            } else {
                PreparedStatement insert = conn.prepareStatement(
                        "INSERT INTO login_attempts (email, attempts, last_attempt) VALUES (?, 1, NOW())");
                insert.setString(1, email);
                insert.executeUpdate();
            }
        }
    }

    public void resetAttempts(String email) throws Exception {
        try (Connection conn = Database.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement("DELETE FROM login_attempts WHERE email = ?");
            stmt.setString(1, email);
            stmt.executeUpdate();
        }
    }
}
