package com.hostelhub.dao;

import com.hostelhub.config.DatabaseConnection;
import com.hostelhub.model.HostelPolicy;
import com.hostelhub.service.HarmonyMatchService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Database access for preferences, roommate requests, complaints and room changes. */
public class StudentFeaturesDao {

    public void savePreferences(long studentId, String sleep, String study,
                                String wake, String cleanliness, String noise)
            throws SQLException {
        String sql = "INSERT INTO roommate_preferences "
                + "(student_id, sleep_schedule, study_habits, wake_time, cleanliness, noise_preference) "
                + "VALUES (?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE sleep_schedule = VALUES(sleep_schedule), "
                + "study_habits = VALUES(study_habits), wake_time = VALUES(wake_time), "
                + "cleanliness = VALUES(cleanliness), noise_preference = VALUES(noise_preference)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            statement.setString(2, sleep);
            statement.setString(3, study);
            statement.setString(4, wake);
            statement.setString(5, cleanliness);
            statement.setString(6, noise);
            statement.executeUpdate();
        }
    }

    public void printPotentialRoommates(long studentId) throws SQLException {
        HarmonyMatchService scorer = new HarmonyMatchService();
        String ownEligibility = findStudentEligibility(studentId);
        HarmonyMatchService.Preferences ownPreferences = findPreferences(studentId);

        String sql = "SELECT s.id, s.full_name, s.hostel_eligibility, p.sleep_schedule, p.study_habits, "
                + "p.wake_time, p.cleanliness, p.noise_preference "
                + "FROM students s JOIN roommate_preferences p ON p.student_id = s.id "
                + "WHERE s.active = TRUE AND s.id <> ? "
                + "AND NOT EXISTS (SELECT 1 FROM allocations a "
                + "WHERE a.student_id = s.id AND a.status = 'APPROVED') "
                + "ORDER BY s.full_name";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);

            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    String otherEligibility = results.getString("hostel_eligibility");
                    if (!HostelPolicy.areStudentsCompatibleForRoommate(ownEligibility, otherEligibility)) {
                        continue;
                    }
                    HarmonyMatchService.Preferences otherPreferences = new HarmonyMatchService.Preferences(
                            results.getString("sleep_schedule"),
                            results.getString("study_habits"),
                            results.getString("wake_time"),
                            results.getString("cleanliness"),
                            results.getString("noise_preference"));

                    HarmonyMatchService.Report report = scorer.compare(
                            ownPreferences, otherPreferences);
                    printMatch(results, ownPreferences, otherPreferences, report);
                }
            }
        }
    }

    private String findStudentEligibility(long studentId) throws SQLException {
        String sql = "SELECT hostel_eligibility FROM students WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new SQLException("Student not found.");
                }
                return results.getString("hostel_eligibility");
            }
        }
    }

    private HarmonyMatchService.Preferences findPreferences(long studentId) throws SQLException {
        String sql = "SELECT sleep_schedule, study_habits, wake_time, cleanliness, noise_preference "
                + "FROM roommate_preferences WHERE student_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);

            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new SQLException("Complete your HarmonyMatch profile first.");
                }
                return new HarmonyMatchService.Preferences(
                        results.getString("sleep_schedule"),
                        results.getString("study_habits"),
                        results.getString("wake_time"),
                        results.getString("cleanliness"),
                        results.getString("noise_preference"));
            }
        }
    }

    private void printMatch(ResultSet student,
                            HarmonyMatchService.Preferences own,
                            HarmonyMatchService.Preferences other,
                            HarmonyMatchService.Report report) throws SQLException {
        var scores = report.parameterScores();
        System.out.printf("%d | %s | %s (%.1f/100)%n",
                student.getLong("id"), student.getString("full_name"),
                report.category(), report.score());
        System.out.printf("  Sleep %s/%s=%d%%; Study %s/%s=%d%%; "
                        + "Wake %s/%s=%d%%; Cleanliness %s/%s=%d%%; "
                        + "Noise %s/%s=%d%%%n",
                own.sleep(), other.sleep(), scores.get(0),
                own.study(), other.study(), scores.get(1),
                own.wake(), other.wake(), scores.get(2),
                own.cleanliness(), other.cleanliness(), scores.get(3),
                own.noise(), other.noise(), scores.get(4));
    }

    public void roommateRequest(long senderId, long receiverId) throws SQLException {
        if (senderId == receiverId) {
            throw new SQLException("You cannot send a request to yourself.");
        }

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                lockStudentsWithProfiles(connection, senderId, receiverId);
                makeSureNoPendingRequestExists(connection, senderId, receiverId);
                insertRoommateRequest(connection, senderId, receiverId);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    private void lockStudentsWithProfiles(Connection connection, long firstId, long secondId)
            throws SQLException {
        String sql = "SELECT s.id, s.hostel_eligibility FROM students s "
                + "JOIN roommate_preferences p ON p.student_id = s.id "
                + "WHERE s.active = TRUE AND s.id IN (?, ?) ORDER BY s.id FOR UPDATE";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, Math.min(firstId, secondId));
            statement.setLong(2, Math.max(firstId, secondId));
            try (ResultSet results = statement.executeQuery()) {
                List<String> eligibilities = new ArrayList<>();
                while (results.next()) {
                    eligibilities.add(results.getString("hostel_eligibility"));
                }
                if (eligibilities.size() != 2) {
                    throw new SQLException(
                            "Both students need active accounts and HarmonyMatch profiles.");
                }
                if (!HostelPolicy.areStudentsCompatibleForRoommate(
                        eligibilities.get(0), eligibilities.get(1))) {
                    throw new SQLException(
                            "Roommate requests are only allowed between students with matching hostel eligibility.");
                }
            }
        }
    }

    private void makeSureNoPendingRequestExists(Connection connection,
                                                long senderId, long receiverId)
            throws SQLException {
        String sql = "SELECT id FROM roommate_requests WHERE status = 'PENDING' "
                + "AND ((sender_id = ? AND receiver_id = ?) "
                + "OR (sender_id = ? AND receiver_id = ?))";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, senderId);
            statement.setLong(2, receiverId);
            statement.setLong(3, receiverId);
            statement.setLong(4, senderId);
            try (ResultSet results = statement.executeQuery()) {
                if (results.next()) {
                    throw new SQLException("A pending request already exists.");
                }
            }
        }
    }

    private void insertRoommateRequest(Connection connection, long senderId, long receiverId)
            throws SQLException {
        // Sending the request records the sender's agreement. The receiver still
        // has to accept before the pairing is marked accepted.
        String sql = "INSERT INTO roommate_requests(sender_id, receiver_id, sender_status) "
                + "VALUES (?, ?, 'ACCEPTED')";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, senderId);
            statement.setLong(2, receiverId);
            statement.executeUpdate();
        }
    }

    public void printRoommateRequests(long studentId) throws SQLException {
        String sql = "SELECT id, sender_id, receiver_id, sender_status, receiver_status, status "
                + "FROM roommate_requests WHERE sender_id = ? OR receiver_id = ? "
                + "ORDER BY created_at DESC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            statement.setLong(2, studentId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    System.out.printf("Request #%d | sender %d | receiver %d | "
                                    + "sender: %s | receiver: %s | %s%n",
                            results.getLong("id"), results.getLong("sender_id"),
                            results.getLong("receiver_id"), results.getString("sender_status"),
                            results.getString("receiver_status"), results.getString("status"));
                }
            }
        }
    }

    public void respondRoommate(long studentId, long requestId, boolean accept)
            throws SQLException {
        String response = accept ? "ACCEPTED" : "REJECTED";
        String sql = "UPDATE roommate_requests SET receiver_status = ?, "
                + "status = CASE WHEN ? = 'REJECTED' THEN 'REJECTED' "
                + "WHEN sender_status = 'ACCEPTED' THEN 'ACCEPTED' ELSE 'PENDING' END "
                + "WHERE id = ? AND receiver_id = ? AND status = 'PENDING'";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, response);
            statement.setString(2, response);
            statement.setLong(3, requestId);
            statement.setLong(4, studentId);
            if (statement.executeUpdate() == 0) {
                throw new SQLException("Incoming pending request not found.");
            }
        }
    }

    public void complaint(long studentId, String category, String description)
            throws SQLException {
        String sql = "INSERT INTO complaints(student_id, category, description) VALUES (?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            statement.setString(2, category);
            statement.setString(3, description);
            statement.executeUpdate();
        }
    }

    public void printComplaints(long studentId) throws SQLException {
        String sql = "SELECT id, category, status, description, admin_response "
                + "FROM complaints WHERE student_id = ? ORDER BY created_at DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    System.out.printf("#%d %s [%s] %s | Admin: %s%n",
                            results.getLong("id"), results.getString("category"),
                            results.getString("status"), results.getString("description"),
                            results.getString("admin_response"));
                }
            }
        }
    }

    public void changeRequest(long studentId, long requestedRoomId, String reason)
            throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                long currentRoomId = findAndLockCurrentRoom(connection, studentId);
                if (currentRoomId == requestedRoomId) {
                    throw new SQLException("That is already your current room.");
                }

                String studentEligibility = lockAndGetStudentEligibility(connection, studentId);
                String requestedPolicy = lockRequestedRoomAndGetPolicy(connection, requestedRoomId);
                if (!HostelPolicy.isHostelCompatible(studentEligibility, requestedPolicy)) {
                    throw new SQLException("Hostel eligibility mismatch: student (" + studentEligibility
                            + ") cannot request a room in a " + requestedPolicy + " hostel.");
                }
                insertRoomChangeRequest(connection, studentId,
                        currentRoomId, requestedRoomId, reason);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    private long findAndLockCurrentRoom(Connection connection, long studentId) throws SQLException {
        String sql = "SELECT room_id FROM allocations "
                + "WHERE student_id = ? AND status = 'APPROVED' FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new SQLException("An active room allocation is required.");
                }
                return results.getLong("room_id");
            }
        }
    }

    private String lockAndGetStudentEligibility(Connection connection, long studentId) throws SQLException {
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

    private String lockRequestedRoomAndGetPolicy(Connection connection, long roomId) throws SQLException {
        String sql = "SELECT h.gender_policy FROM rooms r "
                + "JOIN hostels h ON h.id = r.hostel_id WHERE r.id = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, roomId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new SQLException("Requested room not found.");
                }
                return results.getString("gender_policy");
            }
        }
    }

    private void insertRoomChangeRequest(Connection connection, long studentId,
                                         long currentRoomId, long requestedRoomId,
                                         String reason) throws SQLException {
        String sql = "INSERT INTO room_change_requests "
                + "(student_id, current_room_id, requested_room_id, reason) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            statement.setLong(2, currentRoomId);
            statement.setLong(3, requestedRoomId);
            statement.setString(4, reason);
            statement.executeUpdate();
        }
    }

    public void printChangeRequests(long studentId) throws SQLException {
        String sql = "SELECT id, current_room_id, requested_room_id, status, reason, admin_remarks "
                + "FROM room_change_requests WHERE student_id = ? ORDER BY created_at DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    System.out.printf("#%d room %d -> %d [%s] %s | %s%n",
                            results.getLong("id"), results.getLong("current_room_id"),
                            results.getLong("requested_room_id"), results.getString("status"),
                            results.getString("reason"), results.getString("admin_remarks"));
                }
            }
        }
    }
}
