package com.hostelhub;

import com.hostelhub.model.Complaint;
import com.hostelhub.model.Hostel;
import com.hostelhub.model.LeaveRequest;
import com.hostelhub.model.Room;
import com.hostelhub.model.Student;
import com.hostelhub.service.ReportService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ReportServiceTest {

    private final ReportService reportService = new ReportService();

    @Test
    void hostelOccupancyCalculatesTotalsAndSortsByOccupancyDescending() {
        List<Hostel> hostels = List.of(
                new Hostel(1L, "Pine Boys Hostel", "Block B", "BOYS"),
                new Hostel(2L, "Willow Girls Hostel", "Block D", "GIRLS"));
        List<Room> rooms = List.of(
                new Room(10L, 1L, "B101", "DOUBLE", 2, 1),
                new Room(11L, 1L, "B102", "DOUBLE", 2, 0),
                new Room(20L, 2L, "G101", "DOUBLE", 2, 2));

        var summaries = reportService.computeHostelOccupancy(hostels, rooms);
        assertEquals(2, summaries.size());
        assertEquals("Willow Girls Hostel", summaries.get(0).hostelName());
        assertEquals(100.0, summaries.get(0).occupancyPercentage(), 0.001);
        assertEquals("Pine Boys Hostel", summaries.get(1).hostelName());
        assertEquals(25.0, summaries.get(1).occupancyPercentage(), 0.001);
        assertEquals(3, summaries.get(1).availableBeds());
    }

    @Test
    void studentsGroupedByHostelExcludesInactiveAndGroupsUnallocated() {
        List<Student> students = List.of(
                new Student(1L, "Zara", "R1", "z@test.edu", "111", "GIRLS", true),
                new Student(2L, "Aarav", "R2", "a@test.edu", "222", "BOYS", true),
                new Student(3L, "Inactive", "R3", "i@test.edu", "333", "ANY", false));
        Map<Long, String> activeMap = Map.of(2L, "Pine Boys Hostel");

        var grouped = reportService.groupStudentsByHostel(students, activeMap);
        assertEquals(2, grouped.size());
        assertEquals(1, grouped.get("Pine Boys Hostel").size());
        assertEquals("Aarav", grouped.get("Pine Boys Hostel").get(0).fullName());
        assertEquals(1, grouped.get("Unallocated").size());
        assertEquals("Zara", grouped.get("Unallocated").get(0).fullName());
    }

    @Test
    void complaintsGroupedByStatusAndOpenCategoriesWork() {
        List<Complaint> complaints = List.of(
                new Complaint(1L, 1L, "Wi-Fi", "Slow", Complaint.Status.SUBMITTED, null),
                new Complaint(2L, 2L, "Plumbing", "Tap", Complaint.Status.IN_PROGRESS, "Checking"),
                new Complaint(3L, 3L, "Wi-Fi", "Down", Complaint.Status.RESOLVED, "Fixed"));

        var counts = reportService.countComplaintsByStatus(complaints);
        assertEquals(1L, counts.get(Complaint.Status.SUBMITTED));
        assertEquals(1L, counts.get(Complaint.Status.IN_PROGRESS));
        assertEquals(1L, counts.get(Complaint.Status.RESOLVED));

        var openCategories = reportService.getOpenComplaintCategories(complaints);
        assertEquals(List.of("Plumbing", "Wi-Fi"), openCategories);
    }

    @Test
    void leaveAnalyticsDetectsOverdueAndComputesAverageDays() {
        LocalDate today = LocalDate.of(2026, 12, 12);
        List<LeaveRequest> leaves = List.of(
                new LeaveRequest(1L, 1L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5),
                        "Home", "Break", LeaveRequest.Status.APPROVED, "OK", null),
                new LeaveRequest(2L, 2L, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 12),
                        "City", "Exam", LeaveRequest.Status.COMPLETED, "OK", LocalDate.of(2026, 12, 12)));

        var analytics = reportService.analyzeLeaves(leaves, today);
        assertEquals(1L, analytics.countsByStatus().get(LeaveRequest.Status.APPROVED));
        assertEquals(1L, analytics.countsByStatus().get(LeaveRequest.Status.COMPLETED));
        assertEquals(1, analytics.overdueLeaves().size());
        assertEquals(1L, analytics.overdueLeaves().get(0).id());
        assertEquals(4.0, analytics.averageLeaveDays(), 0.001);
    }
}
