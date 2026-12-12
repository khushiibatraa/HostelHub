package com.hostelhub.dao;

import com.hostelhub.config.DatabaseConnection;
import com.hostelhub.model.HostelPolicy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Database operations for allocation requests and room occupancy changes. */
public class AllocationDao {

    public void request(long studentId, long roomId) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                String studentEligibility = lockActiveStudent(connection, studentId);
                makeSureStudentHasNoOpenRequest(connection, studentId);

                // Lock the room row before checking occupancy and hostel policy.
                RoomPolicyInfo roomInfo = lockRoomAndGetInfo(connection, roomId);
                if (!HostelPolicy.isHostelCompatible(studentEligibility, roomInfo.genderPolicy())) {
                    throw new SQLException("Hostel eligibility mismatch: student (" + studentEligibility
                            + ") cannot request a room in a " + roomInfo.genderPolicy() + " hostel.");
                }
                int occupiedBeds = countApprovedAllocations(connection, roomId);
                if (occupiedBeds >= roomInfo.capacity()) {
                    throw new SQLException("Room is full.");
                }

                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO allocations(student_id, room_id, status) "
                                + "VALUES (?, ?, 'PENDING')")) {
                    statement.setLong(1, studentId);
                    statement.setLong(2, roomId);
                    statement.executeUpdate();
                }

                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public void decide(long requestId, boolean approve) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                AllocationDetails allocation = lockPendingRequest(connection, requestId);

                if (approve) {
                    String studentEligibility = lockStudent(connection, allocation.studentId());
                    RoomPolicyInfo roomInfo = lockRoomAndGetInfo(connection, allocation.roomId());
                    if (!HostelPolicy.isHostelCompatible(studentEligibility, roomInfo.genderPolicy())) {
                        throw new SQLException("Hostel eligibility mismatch: student (" + studentEligibility
                                + ") cannot be approved for a " + roomInfo.genderPolicy() + " hostel.");
                    }
                    int occupiedBeds = countApprovedAllocations(connection, allocation.roomId());

                    if (occupiedBeds >= roomInfo.capacity()) {
                        throw new SQLException("Room capacity has been reached.");
                    }
                    if (hasApprovedAllocation(connection, allocation.studentId())) {
                        throw new SQLException("Student already has an active room allocation.");
                    }
                }

                String newStatus = approve ? "APPROVED" : "REJECTED";
                updateRequestStatus(connection, requestId, newStatus);
                addHistory(connection, requestId, allocation, newStatus);
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    private String lockActiveStudent(Connection connection, long studentId) throws SQLException {
        String sql = "SELECT hostel_eligibility FROM students WHERE id = ? AND active = TRUE FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new SQLException("Student is not active.");
                }
                return results.getString("hostel_eligibility");
            }
        }
    }

    private String lockStudent(Connection connection, long studentId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT hostel_eligibility FROM students WHERE id = ? FOR UPDATE")) {
            statement.setLong(1, studentId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new SQLException("Student no longer exists.");
                }
                return results.getString("hostel_eligibility");
            }
        }
    }

    private void makeSureStudentHasNoOpenRequest(Connection connection, long studentId)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM allocations "
                + "WHERE student_id = ? AND status IN ('PENDING', 'APPROVED')";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            try (ResultSet results = statement.executeQuery()) {
                results.next();
                if (results.getInt(1) > 0) {
                    throw new SQLException("You already have a pending or active allocation.");
                }
            }
        }
    }

    private RoomPolicyInfo lockRoomAndGetInfo(Connection connection, long roomId) throws SQLException {
        String sql = "SELECT r.capacity, h.gender_policy FROM rooms r "
                + "JOIN hostels h ON h.id = r.hostel_id WHERE r.id = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, roomId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new SQLException("Room not found.");
                }
                return new RoomPolicyInfo(results.getInt("capacity"), results.getString("gender_policy"));
            }
        }
    }

    private int countApprovedAllocations(Connection connection, long roomId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM allocations WHERE room_id = ? AND status = 'APPROVED'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, roomId);
            try (ResultSet results = statement.executeQuery()) {
                results.next();
                return results.getInt(1);
            }
        }
    }

    private boolean hasApprovedAllocation(Connection connection, long studentId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM allocations WHERE student_id = ? AND status = 'APPROVED'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            try (ResultSet results = statement.executeQuery()) {
                results.next();
                return results.getInt(1) > 0;
            }
        }
    }

    private AllocationDetails lockPendingRequest(Connection connection, long requestId)
            throws SQLException {
        String sql = "SELECT student_id, room_id FROM allocations "
                + "WHERE id = ? AND status = 'PENDING' FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, requestId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new SQLException("Pending allocation request not found.");
                }
                return new AllocationDetails(results.getLong("student_id"),
                        results.getLong("room_id"));
            }
        }
    }

    private void updateRequestStatus(Connection connection, long requestId, String status)
            throws SQLException {
        String sql = "UPDATE allocations SET status = ?, decided_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            statement.setLong(2, requestId);
            statement.executeUpdate();
        }
    }

    private void addHistory(Connection connection, long requestId,
                            AllocationDetails allocation, String action) throws SQLException {
        String sql = "INSERT INTO allocation_history(allocation_id, student_id, room_id, action) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, requestId);
            statement.setLong(2, allocation.studentId());
            statement.setLong(3, allocation.roomId());
            statement.setString(4, action);
            statement.executeUpdate();
        }
    }

    public void printMine(long studentId) throws SQLException {
        String sql = "SELECT a.id, a.status, h.name, r.room_number "
                + "FROM allocations a JOIN rooms r ON r.id = a.room_id "
                + "JOIN hostels h ON h.id = r.hostel_id "
                + "WHERE a.student_id = ? ORDER BY a.requested_at DESC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    System.out.printf("#%d %-10s %s / %s%n",
                            results.getLong("id"), results.getString("status"),
                            results.getString("name"), results.getString("room_number"));
                }
            }
        }
    }

    public void vacate(long studentId) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                long allocationId;
                long roomId;
                String sql = "SELECT id, room_id FROM allocations "
                        + "WHERE student_id = ? AND status = 'APPROVED' FOR UPDATE";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setLong(1, studentId);
                    try (ResultSet results = statement.executeQuery()) {
                        if (!results.next()) {
                            throw new SQLException("No active allocation to vacate.");
                        }
                        allocationId = results.getLong("id");
                        roomId = results.getLong("room_id");
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE allocations SET status = 'VACATED', "
                                + "decided_at = CURRENT_TIMESTAMP WHERE id = ?")) {
                    statement.setLong(1, allocationId);
                    statement.executeUpdate();
                }

                addHistory(connection, allocationId,
                        new AllocationDetails(studentId, roomId), "VACATED");
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public void cancelPending(long studentId, long allocationId) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                long roomId;
                String findSql = "SELECT room_id FROM allocations "
                        + "WHERE id = ? AND student_id = ? AND status = 'PENDING' FOR UPDATE";
                try (PreparedStatement statement = connection.prepareStatement(findSql)) {
                    statement.setLong(1, allocationId);
                    statement.setLong(2, studentId);
                    try (ResultSet results = statement.executeQuery()) {
                        if (!results.next()) {
                            throw new SQLException("Pending request not found.");
                        }
                        roomId = results.getLong("room_id");
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE allocations SET status = 'CANCELLED', "
                                + "decided_at = CURRENT_TIMESTAMP WHERE id = ?")) {
                    statement.setLong(1, allocationId);
                    statement.executeUpdate();
                }

                addHistory(connection, allocationId,
                        new AllocationDetails(studentId, roomId), "CANCELLED");
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public void printPending() throws SQLException {
        String sql = "SELECT a.id, s.full_name, s.registration_no, h.name, r.room_number "
                + "FROM allocations a JOIN students s ON s.id = a.student_id "
                + "JOIN rooms r ON r.id = a.room_id JOIN hostels h ON h.id = r.hostel_id "
                + "WHERE a.status = 'PENDING' ORDER BY a.requested_at";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                System.out.printf("#%d %s (%s) -> %s/%s%n",
                        results.getLong(1), results.getString(2), results.getString(3),
                        results.getString(4), results.getString(5));
            }
        }
    }

    public void printAll() throws SQLException {
        String sql = "SELECT a.id, s.full_name, s.registration_no, h.name AS hostel, "
                + "r.room_number, a.status, a.requested_at, a.decided_at "
                + "FROM allocations a JOIN students s ON s.id = a.student_id "
                + "JOIN rooms r ON r.id = a.room_id JOIN hostels h ON h.id = r.hostel_id "
                + "ORDER BY a.requested_at DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                System.out.printf("#%d %s (%s) | %s/%s | %s | requested %s | decided %s%n",
                        results.getLong("id"), results.getString("full_name"),
                        results.getString("registration_no"), results.getString("hostel"),
                        results.getString("room_number"), results.getString("status"),
                        results.getTimestamp("requested_at"), results.getTimestamp("decided_at"));
            }
        }
    }

    private record AllocationDetails(long studentId, long roomId) {
    }

    private record RoomPolicyInfo(int capacity, String genderPolicy) {
    }
}
