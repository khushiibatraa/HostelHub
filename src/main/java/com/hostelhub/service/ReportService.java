package com.hostelhub.service;

import com.hostelhub.dao.LeaveDao;
import com.hostelhub.dao.ReportDao;
import com.hostelhub.dao.StudentDao;
import com.hostelhub.model.Complaint;
import com.hostelhub.model.Hostel;
import com.hostelhub.model.LeaveRequest;
import com.hostelhub.model.Room;
import com.hostelhub.model.Student;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.IntSummaryStatistics;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Generates admin Reports & Analytics using Java Lambda expressions and Stream API
 * over actual database records.
 */
public class ReportService {

    public record HostelOccupancySummary(
            long hostelId,
            String hostelName,
            String genderPolicy,
            int totalRooms,
            int totalBeds,
            int occupiedBeds,
            int availableBeds,
            double occupancyPercentage) {
    }

    public record LeaveAnalytics(
            Map<LeaveRequest.Status, Long> countsByStatus,
            List<LeaveRequest> overdueLeaves,
            double averageLeaveDays) {
    }

    private final ReportDao reportDao;
    private final StudentDao studentDao;
    private final LeaveDao leaveDao;

    public ReportService() {
        this(new ReportDao(), new StudentDao(), new LeaveDao());
    }

    public ReportService(ReportDao reportDao, StudentDao studentDao, LeaveDao leaveDao) {
        this.reportDao = reportDao;
        this.studentDao = studentDao;
        this.leaveDao = leaveDao;
    }

    public List<HostelOccupancySummary> getHostelOccupancyReport() throws SQLException {
        List<Hostel> hostels = reportDao.findAllHostels();
        List<Room> rooms = reportDao.findAllRoomsWithOccupancy();
        return computeHostelOccupancy(hostels, rooms);
    }

    /** Stream pipeline: groups rooms by hostel ID, summarizes capacity & occupancy, and sorts by occupancy %. */
    public List<HostelOccupancySummary> computeHostelOccupancy(List<Hostel> hostels, List<Room> rooms) {
        Map<Long, List<Room>> roomsByHostel = rooms.stream()
                .collect(Collectors.groupingBy(Room::hostelId));

        return hostels.stream()
                .map(hostel -> {
                    List<Room> hostelRooms = roomsByHostel.getOrDefault(hostel.id(), List.of());
                    IntSummaryStatistics bedStats = hostelRooms.stream()
                            .collect(Collectors.summarizingInt(Room::capacity));
                    int totalBeds = (int) bedStats.getSum();
                    int occupiedBeds = hostelRooms.stream()
                            .mapToInt(Room::occupancy)
                            .sum();
                    int availableBeds = Math.max(0, totalBeds - occupiedBeds);
                    double occupancyPct = totalBeds == 0 ? 0.0 : (occupiedBeds * 100.0) / totalBeds;
                    return new HostelOccupancySummary(
                            hostel.id(),
                            hostel.name(),
                            hostel.genderPolicy(),
                            hostelRooms.size(),
                            totalBeds,
                            occupiedBeds,
                            availableBeds,
                            occupancyPct);
                })
                .sorted(Comparator.comparingDouble(HostelOccupancySummary::occupancyPercentage).reversed()
                        .thenComparing(HostelOccupancySummary::hostelName))
                .toList();
    }

    public Map<String, List<Student>> getStudentsGroupedByHostel() throws SQLException {
        List<Student> students = studentDao.findAll();
        Map<Long, String> activeHostelMap = reportDao.findActiveStudentHostelMap();
        return groupStudentsByHostel(students, activeHostelMap);
    }

    /** Stream pipeline: filters active students, sorts by name, and groups by assigned hostel (or Unallocated). */
    public Map<String, List<Student>> groupStudentsByHostel(List<Student> students,
                                                            Map<Long, String> studentHostelMap) {
        return students.stream()
                .filter(Student::active)
                .sorted(Comparator.comparing(Student::fullName))
                .collect(Collectors.groupingBy(
                        student -> studentHostelMap.getOrDefault(student.id(), "Unallocated"),
                        LinkedHashMap::new,
                        Collectors.toList()));
    }

    public Map<Complaint.Status, Long> getComplaintsGroupedByStatus() throws SQLException {
        return countComplaintsByStatus(reportDao.findAllComplaints());
    }

    /** Stream pipeline: groups complaints by status and counts each status. */
    public Map<Complaint.Status, Long> countComplaintsByStatus(List<Complaint> complaints) {
        return complaints.stream()
                .collect(Collectors.groupingBy(Complaint::status, Collectors.counting()));
    }

    /** Stream pipeline: extracts distinct complaint categories that have open/pending items. */
    public List<String> getOpenComplaintCategories(List<Complaint> complaints) {
        return complaints.stream()
                .filter(c -> c.status() == Complaint.Status.SUBMITTED
                        || c.status() == Complaint.Status.IN_PROGRESS)
                .map(Complaint::category)
                .distinct()
                .sorted()
                .toList();
    }

    public LeaveAnalytics getLeaveReport(LocalDate today) throws SQLException {
        return analyzeLeaves(leaveDao.findAll(), today == null ? LocalDate.now() : today);
    }

    /** Stream pipeline: groups leaves by status, filters overdue returns, and averages duration in days. */
    public LeaveAnalytics analyzeLeaves(List<LeaveRequest> leaves, LocalDate today) {
        Map<LeaveRequest.Status, Long> countsByStatus = leaves.stream()
                .collect(Collectors.groupingBy(LeaveRequest::status, Collectors.counting()));

        List<LeaveRequest> overdueLeaves = leaves.stream()
                .filter(leave -> leave.isOverdue(today))
                .sorted(Comparator.comparing(LeaveRequest::endDate))
                .toList();

        double averageDays = leaves.stream()
                .collect(Collectors.averagingLong(LeaveRequest::durationDays));

        return new LeaveAnalytics(countsByStatus, overdueLeaves, averageDays);
    }
}
