package com.hostelhub.dao;

import com.hostelhub.config.DatabaseConnection;
import com.hostelhub.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Handles administrator account setup and login. */
public class AuthDao {

    public boolean ensureAdmin(String username, String password) throws SQLException {
        String findAdmin = "SELECT id FROM admins WHERE username = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(findAdmin)) {
            statement.setString(1, username);
            try (ResultSet results = statement.executeQuery()) {
                if (results.next()) {
                    return false;
                }
            }
        }

        String addAdmin = "INSERT INTO admins(username, password_hash) VALUES (?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(addAdmin)) {
            statement.setString(1, username);
            statement.setString(2, PasswordUtil.hash(password));
            statement.executeUpdate();
            return true;
        }
    }

    public boolean adminLogin(String username, String password) throws SQLException {
        String sql = "SELECT password_hash FROM admins "
                + "WHERE username = ? AND active = TRUE";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet results = statement.executeQuery()) {
                return results.next()
                        && PasswordUtil.verify(password, results.getString("password_hash"));
            }
        }
    }
}
