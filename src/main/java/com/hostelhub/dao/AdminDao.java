package com.hostelhub.dao;

import com.hostelhub.config.DatabaseConnection;
import com.hostelhub.model.HostelPolicy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.Set;

/** JDBC queries and updates used by the administrator menus. */
public class AdminDao {

    private void printQuery(String sql) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            ResultSetMetaData columns = results.getMetaData();
            int columnCount = columns.getColumnCount();

            while (results.next()) {
                StringBuilder row = new StringBuilder();
                for (int column = 1; column <= columnCount; column++) {
                    if (column > 1) {
                        row.append(" | ");
                    }
                    row.append(columns.getColumnLabel(column))
                            .append('=').append(results.getString(column));
                }
                System.out.println(row);
            }
        }
    }

    private int runUpdate(String sql, Object... values) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            return statement.executeUpdate();
        }
    }

    public void dashboard() throws SQLException {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM students) AS total_students, "
                + "(SELECT COUNT(*) FROM students WHERE active = TRUE) AS active_students, "
                + "(SELECT COUNT(*) FROM hostels) AS hostels, "
                + "(SELECT COUNT(*) FROM rooms) AS rooms, "
                + "(SELECT COALESCE(SUM(capacity), 0) FROM rooms) AS total_beds, "
                + "(SELECT COUNT(*) FROM allocations WHERE status = 'APPROVED') AS occupied_beds, "
                + "((SELECT COALESCE(SUM(capacity), 0) FROM rooms) - "
                + "(SELECT COUNT(*) FROM allocations WHERE status = 'APPROVED')) AS available_beds, "
                + "(SELECT COUNT(*) FROM allocations WHERE status = 'PENDING') AS pending_allocations, "
                + "(SELECT COUNT(*) FROM complaints "
                + "WHERE status IN ('SUBMITTED', 'IN_PROGRESS')) AS pending_complaints, "
                + "(SELECT COUNT(*) FROM room_change_requests "
                + "WHERE status = 'PENDING') AS pending_room_changes";
        printQuery(sql);
    }

    public void students(String searchText) throws SQLException {
        String sql = "SELECT id, full_name, registration_no, email, phone, hostel_eligibility, active, created_at "
                + "FROM students WHERE full_name LIKE ? OR registration_no LIKE ? "
                + "ORDER BY full_name";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            String search = "%" + searchText + "%";
            statement.setString(1, search);
            statement.setString(2, search);

            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    System.out.printf("%d | %s | %s | %s | %s | eligibility=%s | active=%s%n",
                            results.getLong("id"), results.getString("full_name"),
                            results.getString("registration_no"), results.getString("email"),
                            results.getString("phone"), results.getString("hostel_eligibility"),
                            results.getBoolean("active"));
                }
            }
        }
    }

    public void assignHostelEligibility(long studentId, String eligibility) throws SQLException {
        String normalized = HostelPolicy.normalize(eligibility);
        String sql = "UPDATE students SET hostel_eligibility = ? WHERE id = ?";
        if (runUpdate(sql, normalized, studentId) == 0) {
            throw new SQLException("Student not found.");
        }
    }

    public void updateStudent(long studentId, String name, String email, String phone)
            throws SQLException {
        if (name == null || name.isBlank() || email == null
                || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Enter a name and a valid email address.");
        }

        String sql = "UPDATE students SET full_name = ?, email = ?, phone = ? WHERE id = ?";
        if (runUpdate(sql, name.trim(), email.trim().toLowerCase(), phone, studentId) == 0) {
            throw new SQLException("Student not found.");
        }
    }

    public void deactivateStudent(long studentId) throws SQLException {
        int changed = runUpdate("UPDATE students SET active = FALSE WHERE id = ?", studentId);
        if (changed == 0) {
            throw new SQLException("Student not found.");
        }
    }

    public void hostels() throws SQLException {
        printQuery("SELECT id, name, address, gender_policy FROM hostels ORDER BY name");
    }

    public void addHostel(String name, String address, String policy) throws SQLException {
        String normalizedPolicy = HostelPolicy.normalize(policy);
        String sql = "INSERT INTO hostels(name, address, gender_policy) VALUES (?, ?, ?)";
        runUpdate(sql, name.trim(), address.trim(), normalizedPolicy);
    }

    public void updateHostel(long hostelId, String name, String address, String policy)
            throws SQLException {
        String normalizedPolicy = HostelPolicy.normalize(policy);
        String sql = "UPDATE hostels SET name = ?, address = ?, gender_policy = ? WHERE id = ?";
        if (runUpdate(sql, name.trim(), address.trim(), normalizedPolicy, hostelId) == 0) {
            throw new SQLException("Hostel not found.");
        }
    }

    public void deleteHostel(long hostelId) throws SQLException {
        if (runUpdate("DELETE FROM hostels WHERE id = ?", hostelId) == 0) {
            throw new SQLException("Hostel not found or it still contains rooms.");
        }
    }

    public void addRoom(long hostelId, String roomNumber, String roomType, int capacity)
            throws SQLException {
        if (capacity < 1) {
            throw new IllegalArgumentException("Room capacity must be positive.");
        }
        String sql = "INSERT INTO rooms(hostel_id, room_number, room_type, capacity) "
                + "VALUES (?, ?, ?, ?)";
        runUpdate(sql, hostelId, roomNumber.trim(), roomType.trim(), capacity);
    }

    public void updateRoomDetails(long roomId, String roomNumber,
                                  String roomType, int capacity) throws SQLException {
        if (roomNumber == null || roomNumber.isBlank()) {
            throw new IllegalArgumentException("Room number is required.");
        }
        if (capacity < 1) {
            throw new IllegalArgumentException("Room capacity must be positive.");
        }

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                lockRoom(connection, roomId);
                int currentOccupancy = countOccupants(connection, roomId);
                if (capacity < currentOccupancy) {
                    throw new SQLException("Capacity cannot be below current occupancy ("
                            + currentOccupancy + ").");
                }

                String sql = "UPDATE rooms SET room_number = ?, room_type = ?, capacity = ? "
                        + "WHERE id = ?";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, roomNumber.trim());
                    statement.setString(2, roomType.trim());
                    statement.setInt(3, capacity);
                    statement.setLong(4, roomId);
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    private void lockRoom(Connection connection, long roomId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM rooms WHERE id = ? FOR UPDATE")) {
            statement.setLong(1, roomId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new SQLException("Room not found.");
                }
            }
        }
    }

    private int countOccupants(Connection connection, long roomId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM allocations "
                + "WHERE room_id = ? AND status = 'APPROVED'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, roomId);
            try (ResultSet results = statement.executeQuery()) {
                results.next();
                return results.getInt(1);
            }
        }
    }

    public void deleteRoom(long roomId) throws SQLException {
        int changed = runUpdate("DELETE FROM rooms WHERE id = ?", roomId);
        if (changed == 0) {
            throw new SQLException("Room not found or it still has dependent records.");
        }
    }

    public void complaints() throws SQLException {
        String sql = "SELECT c.id, s.full_name, c.category, c.status, c.description, "
                + "c.admin_response, c.created_at FROM complaints c "
                + "JOIN students s ON s.id = c.student_id ORDER BY c.created_at";
        printQuery(sql);
    }

    public void updateComplaint(long complaintId, String status, String response)
            throws SQLException {
        Set<String> allowedStatuses = Set.of("SUBMITTED", "IN_PROGRESS", "RESOLVED", "REJECTED");
        if (!allowedStatuses.contains(status)) {
            throw new IllegalArgumentException("Choose a valid complaint status.");
        }

        String sql = "UPDATE complaints SET status = ?, admin_response = ? WHERE id = ?";
        if (runUpdate(sql, status, response, complaintId) == 0) {
            throw new SQLException("Complaint not found.");
        }
    }

    public void roomChanges() throws SQLException {
        String sql = "SELECT rc.id, s.full_name, s.registration_no, rc.current_room_id, "
                + "rc.requested_room_id, rc.reason, rc.status, rc.admin_remarks "
                + "FROM room_change_requests rc JOIN students s ON s.id = rc.student_id "
                + "ORDER BY rc.created_at";
        printQuery(sql);
    }

    public void decideRoomChange(long requestId, boolean approve, String remarks)
            throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                RoomChangeDetails change = lockPendingRoomChange(connection, requestId);

                if (approve) {
                    String studentEligibility = lockStudent(connection, change.studentId());
                    long allocationId = findCurrentAllocation(connection, change);
                    RoomPolicyInfo roomInfo = lockRoomAndGetInfo(connection, change.requestedRoomId());
                    if (!HostelPolicy.isHostelCompatible(studentEligibility, roomInfo.genderPolicy())) {
                        throw new SQLException("Hostel eligibility mismatch: student (" + studentEligibility
                                + ") cannot move to a " + roomInfo.genderPolicy() + " hostel.");
                    }
                    if (countOccupants(connection, change.requestedRoomId()) >= roomInfo.capacity()) {
                        throw new SQLException("Requested room is full.");
                    }

                    moveAllocation(connection, allocationId, change);
                    addRoomChangeHistory(connection, allocationId, change);
                    rejectOtherPendingChanges(connection, requestId, change.studentId());
                }

                updateRoomChangeStatus(connection, requestId,
                        approve ? "APPROVED" : "REJECTED", remarks);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    private RoomChangeDetails lockPendingRoomChange(Connection connection, long requestId)
            throws SQLException {
        String sql = "SELECT student_id, current_room_id, requested_room_id "
                + "FROM room_change_requests WHERE id = ? AND status = 'PENDING' FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, requestId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new SQLException("Pending room-change request not found.");
                }
                return new RoomChangeDetails(results.getLong("student_id"),
                        results.getLong("current_room_id"),
                        results.getLong("requested_room_id"));
            }
        }
    }

    private String lockStudent(Connection connection, long studentId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT hostel_eligibility FROM students WHERE id = ? FOR UPDATE")) {
            statement.setLong(1, studentId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new SQLException("Student not found.");
                }
                return results.getString("hostel_eligibility");
            }
        }
    }

    private long findCurrentAllocation(Connection connection, RoomChangeDetails change)
            throws SQLException {
        String sql = "SELECT id FROM allocations WHERE student_id = ? AND room_id = ? "
                + "AND status = 'APPROVED' FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, change.studentId());
            statement.setLong(2, change.currentRoomId());
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new SQLException("Student's current allocation is no longer active.");
                }
                return results.getLong("id");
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
                    throw new SQLException("Requested room not found.");
                }
                return new RoomPolicyInfo(results.getInt("capacity"), results.getString("gender_policy"));
            }
        }
    }

    private void moveAllocation(Connection connection, long allocationId,
                                RoomChangeDetails change) throws SQLException {
        String sql = "UPDATE allocations SET room_id = ?, decided_at = CURRENT_TIMESTAMP "
                + "WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, change.requestedRoomId());
            statement.setLong(2, allocationId);
            statement.executeUpdate();
        }
    }

    private void addRoomChangeHistory(Connection connection, long allocationId,
                                      RoomChangeDetails change) throws SQLException {
        String sql = "INSERT INTO allocation_history(allocation_id, student_id, room_id, action) "
                + "VALUES (?, ?, ?, 'ROOM_CHANGED')";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, allocationId);
            statement.setLong(2, change.studentId());
            statement.setLong(3, change.requestedRoomId());
            statement.executeUpdate();
        }
    }

    private void rejectOtherPendingChanges(Connection connection, long requestId, long studentId)
            throws SQLException {
        String sql = "UPDATE room_change_requests SET status = 'REJECTED', "
                + "admin_remarks = 'Superseded by another approved room change', "
                + "decided_at = CURRENT_TIMESTAMP "
                + "WHERE student_id = ? AND id <> ? AND status = 'PENDING'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            statement.setLong(2, requestId);
            statement.executeUpdate();
        }
    }

    private void updateRoomChangeStatus(Connection connection, long requestId,
                                        String status, String remarks) throws SQLException {
        String sql = "UPDATE room_change_requests SET status = ?, admin_remarks = ?, "
                + "decided_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            statement.setString(2, remarks);
            statement.setLong(3, requestId);
            statement.executeUpdate();
        }
    }

    private record RoomChangeDetails(long studentId, long currentRoomId, long requestedRoomId) {
    }

    private record RoomPolicyInfo(int capacity, String genderPolicy) {
    }

    public void reports() throws SQLException {
        System.out.println("Hostel occupancy:");
        printQuery("SELECT h.name, "
                + "(SELECT COUNT(*) FROM rooms r WHERE r.hostel_id = h.id) AS rooms, "
                + "(SELECT COALESCE(SUM(r.capacity), 0) FROM rooms r WHERE r.hostel_id = h.id) AS beds, "
                + "(SELECT COUNT(*) FROM allocations a JOIN rooms r ON r.id = a.room_id "
                + "WHERE r.hostel_id = h.id AND a.status = 'APPROVED') AS occupied_beds "
                + "FROM hostels h ORDER BY h.name");

        System.out.println("Room occupancy:");
        printQuery("SELECT h.name AS hostel, r.room_number, r.room_type, r.capacity, "
                + "COUNT(a.id) AS occupied, r.capacity - COUNT(a.id) AS available "
                + "FROM rooms r JOIN hostels h ON h.id = r.hostel_id "
                + "LEFT JOIN allocations a ON a.room_id = r.id AND a.status = 'APPROVED' "
                + "GROUP BY r.id, h.name, r.room_number, r.room_type, r.capacity "
                + "ORDER BY h.name, r.room_number");

        System.out.println("Complaint status totals:");
        printQuery("SELECT status, COUNT(*) AS total FROM complaints GROUP BY status ORDER BY status");

        System.out.println("Room-change status totals:");
        printQuery("SELECT status, COUNT(*) AS total FROM room_change_requests "
                + "GROUP BY status ORDER BY status");

        System.out.println("Student allocation list:");
        printQuery("SELECT s.registration_no, s.full_name, h.name AS hostel, r.room_number, "
                + "a.status, a.requested_at FROM allocations a "
                + "JOIN students s ON s.id = a.student_id "
                + "JOIN rooms r ON r.id = a.room_id JOIN hostels h ON h.id = r.hostel_id "
                + "ORDER BY s.full_name, a.requested_at DESC");

        System.out.println("Pending allocation requests:");
        printQuery("SELECT a.id, s.full_name, h.name AS hostel, r.room_number, a.requested_at "
                + "FROM allocations a JOIN students s ON s.id = a.student_id "
                + "JOIN rooms r ON r.id = a.room_id JOIN hostels h ON h.id = r.hostel_id "
                + "WHERE a.status = 'PENDING' ORDER BY a.requested_at");
    }
}
