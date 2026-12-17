package com.controleos.service;

import com.controleos.db.Database;
import com.controleos.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public final class UserService {

    private UserService() {}

    /** Retorna o usuário se login e senha conferem, ou null. */
    public static User authenticate(String login, String password) throws SQLException {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT id, login FROM users WHERE login = ? AND password = ?")) {
            ps.setString(1, login);
            ps.setString(2, Database.hashPassword(password));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new User(rs.getLong("id"), rs.getString("login")) : null;
            }
        }
    }

    /** Todos os usuários, ordenados por login. */
    public static List<User> findAll() throws SQLException {
        List<User> users = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, login FROM users ORDER BY login COLLATE NOCASE")) {
            while (rs.next()) {
                users.add(new User(rs.getLong("id"), rs.getString("login")));
            }
        }
        return users;
    }

    /** True se já existe outro usuário (id diferente de excludeId) com esse login. */
    public static boolean loginExists(String login, Long excludeId) throws SQLException {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT 1 FROM users WHERE login = ? AND id <> ?")) {
            ps.setString(1, login);
            ps.setLong(2, excludeId == null ? -1 : excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Insere o usuário com a senha (gravada como hash) e devolve o id gerado. */
    public static long create(String login, String password) throws SQLException {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO users (login, password) VALUES (?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, login);
            ps.setString(2, Database.hashPassword(password));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    /** Atualiza o login; a senha só é trocada se newPassword não for vazia. */
    public static void update(long id, String login, String newPassword) throws SQLException {
        boolean changePassword = newPassword != null && !newPassword.isEmpty();
        String sql = changePassword
                ? "UPDATE users SET login = ?, password = ? WHERE id = ?"
                : "UPDATE users SET login = ? WHERE id = ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, login);
            if (changePassword) {
                ps.setString(i++, Database.hashPassword(newPassword));
            }
            ps.setLong(i, id);
            ps.executeUpdate();
        }
    }

    public static int count() throws SQLException {
        try (Connection conn = Database.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users")) {
            rs.next();
            return rs.getInt(1);
        }
    }

    public static void delete(long id) throws SQLException {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }
}
