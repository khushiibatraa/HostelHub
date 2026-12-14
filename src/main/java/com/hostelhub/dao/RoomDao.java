package com.hostelhub.dao;

import com.hostelhub.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Queries the hostel and room lists shown in the student portal. */
public class RoomDao {

    private static final String ROOM_COLUMNS = "SELECT h.name, r.id, r.room_number, "
            + "r.room_type, r.capacity, COUNT(a.id) AS occupied "
            + "FROM rooms r JOIN hostels h ON h.id = r.hostel_id "
            + "LEFT JOIN allocations a ON a.room_id = r.id AND a.status = 'APPROVED' ";

    public void printHostels() throws SQLException {
        String sql = "SELECT id, name, address, gender_policy FROM hostels ORDER BY name";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                System.out.printf("%d | %s | %s | policy: %s%n",
                        results.getLong("id"), results.getString("name"),
                        results.getString("address"), results.getString("gender_policy"));
            }
        }
    }

    public void printAvailableRooms() throws SQLException {
        String sql = ROOM_COLUMNS
                + "GROUP BY h.name, r.id, r.room_number, r.room_type, r.capacity "
                + "ORDER BY h.name, r.room_number";
        printRooms(sql, null, null, false);
    }

    public void printRooms(String hostelName, String roomType, boolean availableOnly)
            throws SQLException {
        String sql = ROOM_COLUMNS
                + "WHERE h.name LIKE ? AND r.room_type LIKE ? "
                + "GROUP BY h.name, r.id, r.room_number, r.room_type, r.capacity "
                + "HAVING (? = FALSE OR COUNT(a.id) < r.capacity) "
                + "ORDER BY h.name, r.room_number";
        printRooms(sql, hostelName, roomType, availableOnly);
    }

    private void printRooms(String sql, String hostelName, String roomType,
                            boolean availableOnly) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (hostelName != null) {
                statement.setString(1, "%" + hostelName + "%");
                statement.setString(2, "%" + roomType + "%");
                statement.setBoolean(3, availableOnly);
            }

            try (ResultSet results = statement.executeQuery()) {
                printRoomHeading();
                while (results.next()) {
                    printRoom(results);
                }
            }
        }
    }

    private void printRoomHeading() {
        System.out.printf("%-5s %-20s %-8s %-10s %s%n",
                "ID", "HOSTEL", "ROOM", "TYPE", "BEDS");
    }

    private void printRoom(ResultSet room) throws SQLException {
        System.out.printf("%-5d %-20s %-8s %-10s %d/%d%n",
                room.getLong("id"), room.getString("name"), room.getString("room_number"),
                room.getString("room_type"), room.getInt("occupied"), room.getInt("capacity"));
    }
}
