package com.hostelhub.service;

import com.hostelhub.dao.AdminDao;
import com.hostelhub.dao.AllocationDao;
import com.hostelhub.dao.AuthDao;
import com.hostelhub.dao.RoomDao;
import com.hostelhub.dao.StudentDao;
import com.hostelhub.dao.StudentFeaturesDao;
import com.hostelhub.model.HostelPolicy;

import java.sql.SQLException;
import java.util.Locale;

/** Holds the rules used by the student and administrator menus. */
public class HostelService {

    private final StudentDao studentDao = new StudentDao();
    private final AllocationDao allocationDao = new AllocationDao();
    private final RoomDao roomDao = new RoomDao();
    private final AuthDao authDao = new AuthDao();
    private final StudentFeaturesDao studentFeaturesDao = new StudentFeaturesDao();
    private final AdminDao adminDao = new AdminDao();

    public long register(String name, String registrationNumber, String email,
                         String phone, String password) throws SQLException {
        return register(name, registrationNumber, email, phone, password, HostelPolicy.ANY);
    }

    public long register(String name, String registrationNumber, String email,
                         String phone, String password, String hostelEligibility) throws SQLException {
        if (name == null || name.isBlank()
                || registrationNumber == null || registrationNumber.isBlank()
                || email == null || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException(
                    "Name, registration number and a valid email are required.");
        }
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters.");
        }
        String normalizedEligibility = HostelPolicy.normalize(hostelEligibility);

        return studentDao.register(
                name.trim(), registrationNumber.trim(),
                email.trim().toLowerCase(Locale.ROOT), phone, password, normalizedEligibility);
    }

    public long login(String username, String password) throws SQLException {
        return studentDao.login(username, password);
    }

    public boolean adminLogin(String username, String password) throws SQLException {
        return authDao.adminLogin(username, password);
    }

    public boolean createInitialAdmin(String username, String password) throws SQLException {
        if (username == null || username.isBlank()
                || password == null || password.length() < 12) {
            throw new IllegalArgumentException(
                    "Use an admin password of at least 12 characters.");
        }
        return authDao.ensureAdmin(username.trim(), password);
    }

    public String profile(long studentId) throws SQLException {
        return studentDao.profile(studentId);
    }

    public void updateProfile(long studentId, String name, String email, String phone)
            throws SQLException {
        studentDao.updateProfile(studentId, name, email, phone);
    }

    public void changePassword(long studentId, String currentPassword, String newPassword)
            throws SQLException {
        studentDao.changePassword(studentId, currentPassword, newPassword);
    }

    public void browseHostels() throws SQLException {
        roomDao.printHostels();
    }

    public void rooms() throws SQLException {
        roomDao.printAvailableRooms();
    }

    public void rooms(String hostelName, String roomType, boolean availableOnly)
            throws SQLException {
        roomDao.printRooms(hostelName, roomType, availableOnly);
    }

    public void request(long studentId, long roomId) throws SQLException {
        allocationDao.request(studentId, roomId);
    }

    public void allocations(long studentId) throws SQLException {
        allocationDao.printMine(studentId);
    }

    public void vacate(long studentId) throws SQLException {
        allocationDao.vacate(studentId);
    }

    public void cancelAllocation(long studentId, long requestId) throws SQLException {
        allocationDao.cancelPending(studentId, requestId);
    }

    public void pending() throws SQLException {
        allocationDao.printPending();
    }

    public void allAllocations() throws SQLException {
        allocationDao.printAll();
    }

    public void decide(long requestId, boolean approve) throws SQLException {
        allocationDao.decide(requestId, approve);
    }

    public void preferences(long studentId, String sleep, String study,
                            String wake, String cleanliness, String noise)
            throws SQLException {
        requireChoice(sleep, "early sleeper", "moderate", "night owl");
        requireChoice(study, "silent study", "occasional group study", "frequent group study");
        requireChoice(wake, "early", "moderate", "late");
        requireChoice(cleanliness, "very clean", "moderately clean", "relaxed");
        requireChoice(noise, "silence", "low noise", "comfortable with noise");

        // Keeping the saved values consistent makes later comparisons simpler.
        studentFeaturesDao.savePreferences(
                studentId, normalize(sleep), normalize(study), normalize(wake),
                normalize(cleanliness), normalize(noise));
    }

    public void potentialRoommates(long studentId) throws SQLException {
        studentFeaturesDao.printPotentialRoommates(studentId);
    }

    public void sendRoommateRequest(long senderId, long receiverId) throws SQLException {
        studentFeaturesDao.roommateRequest(senderId, receiverId);
    }

    public void roommateRequests(long studentId) throws SQLException {
        studentFeaturesDao.printRoommateRequests(studentId);
    }

    public void respondRoommate(long studentId, long requestId, boolean accept)
            throws SQLException {
        studentFeaturesDao.respondRoommate(studentId, requestId, accept);
    }

    public void complaint(long studentId, String category, String description)
            throws SQLException {
        requireChoice(category, "Maintenance", "Electrical", "Plumbing",
                "Cleanliness", "Wi-Fi", "Other");
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Complaint description is required.");
        }
        studentFeaturesDao.complaint(studentId, category, description.trim());
    }

    public void complaints(long studentId) throws SQLException {
        studentFeaturesDao.printComplaints(studentId);
    }

    public void changeRequest(long studentId, long requestedRoomId, String reason)
            throws SQLException {
        if (requestedRoomId <= 0 || reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Choose a room and provide a reason.");
        }
        studentFeaturesDao.changeRequest(studentId, requestedRoomId, reason.trim());
    }

    public void changeRequests(long studentId) throws SQLException {
        studentFeaturesDao.printChangeRequests(studentId);
    }

    public void adminDashboard() throws SQLException {
        adminDao.dashboard();
    }

    public void students(String searchText) throws SQLException {
        adminDao.students(searchText);
    }

    public void updateStudent(long studentId, String name, String email, String phone)
            throws SQLException {
        adminDao.updateStudent(studentId, name, email, phone);
    }

    public void deactivateStudent(long studentId) throws SQLException {
        adminDao.deactivateStudent(studentId);
    }

    public void assignHostelEligibility(long studentId, String eligibility) throws SQLException {
        adminDao.assignHostelEligibility(studentId, HostelPolicy.normalize(eligibility));
    }

    public void hostels() throws SQLException {
        adminDao.hostels();
    }

    public void addHostel(String name, String address, String policy) throws SQLException {
        adminDao.addHostel(name, address, policy);
    }

    public void updateHostel(long hostelId, String name, String address, String policy)
            throws SQLException {
        adminDao.updateHostel(hostelId, name, address, policy);
    }

    public void deleteHostel(long hostelId) throws SQLException {
        adminDao.deleteHostel(hostelId);
    }

    public void addRoom(long hostelId, String roomNumber, String roomType, int capacity)
            throws SQLException {
        adminDao.addRoom(hostelId, roomNumber, roomType, capacity);
    }

    public void updateRoomDetails(long roomId, String roomNumber,
                                  String roomType, int capacity) throws SQLException {
        adminDao.updateRoomDetails(roomId, roomNumber, roomType, capacity);
    }

    public void deleteRoom(long roomId) throws SQLException {
        adminDao.deleteRoom(roomId);
    }

    public void complaintsAdmin() throws SQLException {
        adminDao.complaints();
    }

    public void updateComplaint(long complaintId, String status, String response)
            throws SQLException {
        adminDao.updateComplaint(complaintId, status, response);
    }

    public void roomChangesAdmin() throws SQLException {
        adminDao.roomChanges();
    }

    public void decideRoomChange(long requestId, boolean approve, String remarks)
            throws SQLException {
        adminDao.decideRoomChange(requestId, approve, remarks);
    }

    public void reports() throws SQLException {
        adminDao.reports();
    }

    private String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private void requireChoice(String value, String... choices) {
        if (value != null) {
            for (String choice : choices) {
                if (value.trim().equalsIgnoreCase(choice)) {
                    return;
                }
            }
        }
        throw new IllegalArgumentException("Choose one of: " + String.join(", ", choices));
    }
}
