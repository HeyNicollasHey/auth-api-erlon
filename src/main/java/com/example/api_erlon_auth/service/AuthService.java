package com.example.api_erlon_auth.service;

import java.sql.*;
import java.util.Base64;
import com.example.api_erlon_auth.dto.*;
import com.example.api_erlon_auth.model.User;
import com.example.api_erlon_auth.repository.Database;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    public String signup(SignupRequest req) throws Exception {
        try (Connection conn = Database.getConnection()) {
            PreparedStatement check = conn.prepareStatement("SELECT id FROM user_app WHERE email = ?");
            check.setString(1, req.email);
            ResultSet rs = check.executeQuery();
            if (rs.next()) throw new RuntimeException("Email já cadastrado.");

            PreparedStatement stmt = conn.prepareStatement(
                    "INSERT INTO user_app (email, doc_number, password, username, full_name, loggedin, created_at, updated_at) VALUES (?, ?, ?, ?, ?, false, NOW(), NOW())",
                    Statement.RETURN_GENERATED_KEYS
            );
            stmt.setString(1, req.email);
            stmt.setString(2, req.docNumber);
            stmt.setString(3, req.password);
            stmt.setString(4, req.username);
            stmt.setString(5, req.fullName);
            stmt.executeUpdate();

            ResultSet keys = stmt.getGeneratedKeys();
            keys.next();
            int userId = keys.getInt(1);

            String token = generateToken(req.email, req.docNumber);
            saveToken(conn, userId, token);

            return token;
        }
    }

    @Autowired
    private LoginAttemptService loginAttemptService;

    public String login(LoginRequest req) throws Exception {
        try (Connection conn = Database.getConnection()) {
            if (loginAttemptService.isBlocked(req.login)) {
                throw new RuntimeException("Usuário bloqueado por muitas tentativas. Tente novamente em 10 minutos.");
            }

            PreparedStatement stmt = conn.prepareStatement("SELECT id, password, doc_number FROM user_app WHERE email = ?");
            stmt.setString(1, req.login);
            ResultSet rs = stmt.executeQuery();

            if (!rs.next()) {
                loginAttemptService.recordFailedAttempt(req.login);
                throw new RuntimeException("Email não encontrado.");
            }

            if (!rs.getString("password").equals(req.password)) {
                loginAttemptService.recordFailedAttempt(req.login);
                throw new RuntimeException("Senha incorreta.");
            }

            loginAttemptService.resetAttempts(req.login);

            int userId = rs.getInt("id");
            String token = generateToken(req.login, rs.getString("doc_number"));
            saveToken(conn, userId, token);

            PreparedStatement upd = conn.prepareStatement("UPDATE user_app SET loggedin = true WHERE id = ?");
            upd.setInt(1, userId);
            upd.executeUpdate();

            return token;
        }
    }

    public String recoverPassword(RecoverPasswordRequest req) throws Exception {
        try (Connection conn = Database.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement("SELECT id FROM user_app WHERE doc_number = ? AND email = ?");
            stmt.setString(1, req.document);
            stmt.setString(2, req.email);
            ResultSet rs = stmt.executeQuery();

            if (!rs.next()) throw new RuntimeException("Usuário não encontrado.");
            int userId = rs.getInt("id");

            PreparedStatement upd = conn.prepareStatement("UPDATE user_app SET password = ?, updated_at = NOW() WHERE id = ?");
            upd.setString(1, req.newPassword);
            upd.setInt(2, userId);
            upd.executeUpdate();

            String token = generateToken(req.email, req.document);
            saveToken(conn, userId, token);

            return token;
        }
    }

    public void logout(String token) throws Exception {
        try (Connection conn = Database.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement("DELETE FROM token WHERE token = ?");
            stmt.setString(1, token);
            int rows = stmt.executeUpdate();

            if (rows == 0) throw new RuntimeException("Token inválido.");
        }
    }

    public User getUserByToken(String token) throws Exception {
        if (token == null || token.isEmpty()) {
            throw new RuntimeException("Token ausente");
        }

        try (Connection conn = Database.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement("""
                SELECT u.* FROM user_app u
                INNER JOIN token t ON t.id_user = u.id
                WHERE t.token = ?
            """);
            stmt.setString(1, token);
            ResultSet rs = stmt.executeQuery();

            if (!rs.next()) {
                throw new RuntimeException("Token inválido ou usuário não encontrado");
            }

            User user = new User();
            user.id = rs.getInt("id");
            user.email = rs.getString("email");
            user.docNumber = rs.getString("doc_number");
            user.username = rs.getString("username");
            user.fullName = rs.getString("full_name");
            user.loggedin = rs.getBoolean("loggedin");
            user.createdAt = rs.getTimestamp("created_at");
            user.updatedAt = rs.getTimestamp("updated_at");

            return user;
        }
    }

    private String generateToken(String email, String docNumber) {
        return Base64.getEncoder().encodeToString((email + ":" + docNumber).getBytes());
    }

    private void saveToken(Connection conn, int userId, String token) throws SQLException {
        PreparedStatement stmt = conn.prepareStatement("INSERT INTO token (id_user, token, created_at) VALUES (?, ?, NOW())");
        stmt.setInt(1, userId);
        stmt.setString(2, token);
        stmt.executeUpdate();
    }
}
