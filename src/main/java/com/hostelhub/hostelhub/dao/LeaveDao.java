package com.hostelhub.dao;

import com.hostelhub.config.DatabaseConnection;
import com.hostelhub.model.LeaveRequest;
import com.hostelhub.repository.Repository;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JDBC persistence for student leave requests, approvals, and returns. */
public class LeaveDao implements Repository<LeaveRequest, Long> {

    @Override
    public LeaveRequest save(LeaveRequest leave) throws SQLException {
        String sql = "INSERT INTO leave_requests "
                + "(student_id, start_date, end_date, destination, reason, status) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, leave.studentId());
            statement.setDate(2, Date.valueOf(leave.startDate()));
            statement.setDate(3, Date.valueOf(leave.endDate()));
            statement.setString(4, leave.destination());
            statement.setString(5, leave.reason());
            statement.setString(6, leave.status().name());
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("The database did not return a leave request ID.");
                }
                long id = keys.getLong(1);
                return new LeaveRequest(
                        id, leave.studentId(), leave.startDate(), leave.endDate(),
                        leave.destination(), leave.reason(), leave.status(),
                        leave.adminRemarks(), leave.actualReturnDate());
            }
        }
    }

    @Override
    public Optional<LeaveRequest> findById(Long id) throws SQLException {
        String sql = "SELECT id, student_id, start_date, end_date, destination, reason, "
                + "status, admin_remarks, actual_return_date FROM leave_requests WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapLeave(rs));
            }
        }
    }

    @Override
    public List<LeaveRequest> findAll() throws SQLException {
        String sql = "SELECT id, student_id, start_date, end_date, destination, reason, "
                + "status, admin_remarks, actual_return_date FROM leave_requests ORDER BY created_at DESC, id DESC";
        List<LeaveRequest> list = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                list.add(mapLeave(rs));
            }
        }
        return list;
    }

    @Override
    public boolean deleteById(Long id) throws SQLException {
        String sql = "DELETE FROM leave_requests WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        }
    }

    public List<LeaveRequest> findByStudentId(long studentId) throws SQLException {
        String sql = "SELECT id, student_id, start_date, end_date, destination, reason, "
                + "status, admin_remarks, actual_return_date "
                + "FROM leave_requests WHERE student_id = ? ORDER BY created_at DESC, id DESC";
        List<LeaveRequest> list = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    list.add(mapLeave(rs));
                }
            }
        }
        return list;
    }

    public List<LeaveRequest> findByStatus(LeaveRequest.Status status) throws SQLException {
        String sql = "SELECT id, student_id, start_date, end_date, destination, reason, "
                + "status, admin_remarks, actual_return_date "
                + "FROM leave_requests WHERE status = ? ORDER BY start_date, id";
        List<LeaveRequest> list = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    list.add(mapLeave(rs));
                }
            }
        }
        return list;
    }

    public List<LeaveRequest> findOverdue(LocalDate today) throws SQLException {
        String sql = "SELECT id, student_id, start_date, end_date, destination, reason, "
                + "status, admin_remarks, actual_return_date "
                + "FROM leave_requests WHERE status = 'APPROVED' AND end_date < ? "
                + "ORDER BY end_date, id";
        List<LeaveRequest> list = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, Date.valueOf(today));
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    list.add(mapLeave(rs));
                }
            }
        }
        return list;
    }

    public void cancelPending(long studentId, long leaveId) throws SQLException {
        String sql = "UPDATE leave_requests SET status = 'CANCELLED', decided_at = CURRENT_TIMESTAMP "
                + "WHERE id = ? AND student_id = ? AND status = 'PENDING'";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, leaveId);
            statement.setLong(2, studentId);
            if (statement.executeUpdate() == 0) {
                throw new SQLException("Pending leave request not found.");
            }
        }
    }

    public void decide(long leaveId, boolean approve, String remarks) throws SQLException {
        String newStatus = approve ? LeaveRequest.Status.APPROVED.name() : LeaveRequest.Status.REJECTED.name();
        String sql = "UPDATE leave_requests SET status = ?, admin_remarks = ?, decided_at = CURRENT_TIMESTAMP "
                + "WHERE id = ? AND status = 'PENDING'";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, newStatus);
            statement.setString(2, remarks);
            statement.setLong(3, leaveId);
            if (statement.executeUpdate() == 0) {
                throw new SQLException("Pending leave request not found.");
            }
        }
    }

    public void recordReturn(long leaveId, Long studentIdOrNull, LocalDate actualReturnDate)
            throws SQLException {
        String sql = studentIdOrNull == null
                ? "UPDATE leave_requests SET status = 'COMPLETED', actual_return_date = ? "
                + "WHERE id = ? AND status = 'APPROVED'"
                : "UPDATE leave_requests SET status = 'COMPLETED', actual_return_date = ? "
                + "WHERE id = ? AND student_id = ? AND status = 'APPROVED'";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, Date.valueOf(actualReturnDate));
            statement.setLong(2, leaveId);
            if (studentIdOrNull != null) {
                statement.setLong(3, studentIdOrNull);
            }
            if (statement.executeUpdate() == 0) {
                throw new SQLException("Approved leave request not found.");
            }
        }
    }

    private LeaveRequest mapLeave(ResultSet rs) throws SQLException {
        Date returnDate = rs.getDate("actual_return_date");
        return new LeaveRequest(
                rs.getLong("id"),
                rs.getLong("student_id"),
                rs.getDate("start_date").toLocalDate(),
                rs.getDate("end_date").toLocalDate(),
                rs.getString("destination"),
                rs.getString("reason"),
                LeaveRequest.Status.valueOf(rs.getString("status")),
                rs.getString("admin_remarks"),
                returnDate == null ? null : returnDate.toLocalDate());
    }
}
