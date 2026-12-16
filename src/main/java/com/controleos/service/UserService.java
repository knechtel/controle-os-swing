package com.controleos.service;

import com.controleos.db.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class UserService {

    private UserService() {}

    /** Retorna true se login e senha conferem. */
    public static boolean authenticate(String login, String password) throws SQLException {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT id FROM users WHERE login = ? AND password = ?")) {
            ps.setString(1, login);
            ps.setString(2, Database.hashPassword(password));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
