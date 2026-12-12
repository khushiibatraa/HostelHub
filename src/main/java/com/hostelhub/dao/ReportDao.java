package com.hostelhub.dao;

import com.hostelhub.config.DatabaseConnection;
import com.hostelhub.model.Complaint;
import com.hostelhub.model.Hostel;
import com.hostelhub.model.Room;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Read-only JDBC queries loading domain records for Stream API reports and CSV exports. */
public class ReportDao {

    public record AllocationExportRow(
            long id,
            String studentName,
            String registrationNo,
            String hostelName,
            String roomNumber,
            String status,
            Timestamp requestedAt,
            Timestamp decidedAt) {
    }

    public List<Hostel> findAllHostels() throws SQLException {
        String sql = "SELECT id, name, address, gender_policy FROM hostels ORDER BY name";
        List<Hostel> hostels = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                hostels.add(new Hostel(
                        rs.getLong("id"),
                        rs.getString("name"),
                        rs.getString("address"),
                        rs.getString("gender_policy")));
            }
        }
        return hostels;
    }

    public List<Room> findAllRoomsWithOccupancy() throws SQLException {
        String sql = "SELECT r.id, r.hostel_id, r.room_number, r.room_type, r.capacity, "
                + "COUNT(a.id) AS occupied "
                + "FROM rooms r "
                + "LEFT JOIN allocations a ON a.room_id = r.id AND a.status = 'APPROVED' "
                + "GROUP BY r.id, r.hostel_id, r.room_number, r.room_type, r.capacity "
                + "ORDER BY r.hostel_id, r.room_number";
        List<Room> rooms = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                rooms.add(new Room(
                        rs.getLong("id"),
                        rs.getLong("hostel_id"),
                        rs.getString("room_number"),
                        rs.getString("room_type"),
                        rs.getInt("capacity"),
                        rs.getInt("occupied")));
            }
        }
        return rooms;
    }

    /** Maps student ID to their currently approved hostel name. */
    public Map<Long, String> findActiveStudentHostelMap() throws SQLException {
        String sql = "SELECT a.student_id, h.name AS hostel_name "
                + "FROM allocations a "
                + "JOIN rooms r ON r.id = a.room_id "
                + "JOIN hostels h ON h.id = r.hostel_id "
                + "WHERE a.status = 'APPROVED'";
        Map<Long, String> map = new HashMap<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getLong("student_id"), rs.getString("hostel_name"));
            }
        }
        return map;
    }

    public List<Complaint> findAllComplaints() throws SQLException {
        String sql = "SELECT id, student_id, category, description, status, admin_response "
                + "FROM complaints ORDER BY created_at DESC, id DESC";
        List<Complaint> complaints = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                complaints.add(new Complaint(
                        rs.getLong("id"),
                        rs.getLong("student_id"),
                        rs.getString("category"),
                        rs.getString("description"),
                        Complaint.Status.valueOf(rs.getString("status")),
                        rs.getString("admin_response")));
            }
        }
        return complaints;
    }

    public List<AllocationExportRow> findAllAllocationsForExport() throws SQLException {
        String sql = "SELECT a.id, s.full_name, s.registration_no, h.name AS hostel, "
                + "r.room_number, a.status, a.requested_at, a.decided_at "
                + "FROM allocations a "
                + "JOIN students s ON s.id = a.student_id "
                + "JOIN rooms r ON r.id = a.room_id "
                + "JOIN hostels h ON h.id = r.hostel_id "
                + "ORDER BY a.requested_at DESC, a.id DESC";
        List<AllocationExportRow> rows = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                rows.add(new AllocationExportRow(
                        rs.getLong("id"),
                        rs.getString("full_name"),
                        rs.getString("registration_no"),
                        rs.getString("hostel"),
                        rs.getString("room_number"),
                        rs.getString("status"),
                        rs.getTimestamp("requested_at"),
                        rs.getTimestamp("decided_at")));
            }
        }
        return rows;
    }
}
