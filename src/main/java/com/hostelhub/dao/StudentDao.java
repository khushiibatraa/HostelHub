package com.hostelhub.dao;

import com.hostelhub.config.DatabaseConnection;
import com.hostelhub.model.HostelPolicy;
import com.hostelhub.model.Student;
import com.hostelhub.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Reads and updates student accounts in MySQL. */
public class StudentDao {

    public long register(String name, String registrationNumber, String email,
                         String phone, String password) throws SQLException {
        return register(name, registrationNumber, email, phone, password, HostelPolicy.ANY);
    }

    public long register(String name, String registrationNumber, String email,
                         String phone, String password, String hostelEligibility) throws SQLException {
        String normalizedEligibility = HostelPolicy.normalize(hostelEligibility);
        String sql = "INSERT INTO students "
                + "(full_name, registration_no, email, phone, hostel_eligibility, password_hash) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name);
            statement.setString(2, registrationNumber);
            statement.setString(3, email.toLowerCase(Locale.ROOT));
            statement.setString(4, phone);
            statement.setString(5, normalizedEligibility);
            statement.setString(6, PasswordUtil.hash(password));
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("The database did not return a student ID.");
                }
                return keys.getLong(1);
            }
        }
    }

    public long login(String loginName, String password) throws SQLException {
        String sql = "SELECT id, password_hash FROM students "
                + "WHERE active = TRUE AND (email = ? OR registration_no = ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, loginName);
            statement.setString(2, loginName);

            try (ResultSet results = statement.executeQuery()) {
                if (results.next()
                        && PasswordUtil.verify(password, results.getString("password_hash"))) {
                    return results.getLong("id");
                }
            }
        }
        return -1;
    }

    public String profile(long studentId) throws SQLException {
        String sql = "SELECT full_name, registration_no, email, phone, hostel_eligibility "
                + "FROM students WHERE id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);

            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    return "Profile not found.";
                }
                return results.getString("full_name") + " | "
                        + results.getString("registration_no") + " | "
                        + results.getString("email") + " | "
                        + results.getString("phone") + " | Eligibility: "
                        + results.getString("hostel_eligibility");
            }
        }
    }

    public Optional<Student> findById(long studentId) throws SQLException {
        String sql = "SELECT id, full_name, registration_no, email, phone, hostel_eligibility, active "
                + "FROM students WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapStudent(rs));
            }
        }
    }

    public List<Student> findAll() throws SQLException {
        String sql = "SELECT id, full_name, registration_no, email, phone, hostel_eligibility, active "
                + "FROM students ORDER BY id";
        List<Student> list = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                list.add(mapStudent(rs));
            }
        }
        return list;
    }

    private Student mapStudent(ResultSet rs) throws SQLException {
        return new Student(
                rs.getLong("id"),
                rs.getString("full_name"),
                rs.getString("registration_no"),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("hostel_eligibility"),
                rs.getBoolean("active"));
    }

    public void updateProfile(long studentId, String name, String email, String phone)
            throws SQLException {
        if (name == null || name.isBlank() || email == null
                || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Enter a name and a valid email address.");
        }

        String sql = "UPDATE students SET full_name = ?, email = ?, phone = ? "
                + "WHERE id = ? AND active = TRUE";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name.trim());
            statement.setString(2, email.trim().toLowerCase(Locale.ROOT));
            statement.setString(3, phone);
            statement.setLong(4, studentId);

            if (statement.executeUpdate() == 0) {
                throw new SQLException("Student was not found or is inactive.");
            }
        }
    }

    public void changePassword(long studentId, String currentPassword, String newPassword)
            throws SQLException {
        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters.");
        }

        String findPassword = "SELECT password_hash FROM students "
                + "WHERE id = ? AND active = TRUE";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(findPassword)) {
            statement.setLong(1, studentId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()
                        || !PasswordUtil.verify(currentPassword,
                        results.getString("password_hash"))) {
                    throw new SQLException("Current password is incorrect.");
                }
            }
        }

        String updatePassword = "UPDATE students SET password_hash = ? "
                + "WHERE id = ? AND active = TRUE";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(updatePassword)) {
            statement.setString(1, PasswordUtil.hash(newPassword));
            statement.setLong(2, studentId);
            statement.executeUpdate();
        }
    }
}
