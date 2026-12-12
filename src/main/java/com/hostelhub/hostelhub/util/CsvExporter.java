package com.hostelhub.util;

import com.hostelhub.dao.ReportDao;
import com.hostelhub.model.Complaint;
import com.hostelhub.model.LeaveRequest;
import com.hostelhub.model.Student;
import com.hostelhub.service.ReportService;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Exports domain and report records to CSV files using BufferedWriter and try-with-resources.
 */
public class CsvExporter {

    public int exportStudents(Path outputPath, List<Student> students) throws IOException {
        prepareParentDirectory(outputPath);
        try (BufferedWriter writer = Files.newBufferedWriter(outputPath, StandardCharsets.UTF_8)) {
            writer.write("id,full_name,registration_no,email,phone,hostel_eligibility,active");
            writer.newLine();
            for (Student s : students) {
                writer.write(String.join(",",
                        String.valueOf(s.id()),
                        escape(s.fullName()),
                        escape(s.registrationNumber()),
                        escape(s.email()),
                        escape(s.phone()),
                        escape(s.hostelEligibility()),
                        String.valueOf(s.active())));
                writer.newLine();
            }
        }
        return students.size();
    }

    public int exportAllocations(Path outputPath, List<ReportDao.AllocationExportRow> allocations)
            throws IOException {
        prepareParentDirectory(outputPath);
        try (BufferedWriter writer = Files.newBufferedWriter(outputPath, StandardCharsets.UTF_8)) {
            writer.write("id,student_name,registration_no,hostel,room_number,status,requested_at,decided_at");
            writer.newLine();
            for (ReportDao.AllocationExportRow row : allocations) {
                writer.write(String.join(",",
                        String.valueOf(row.id()),
                        escape(row.studentName()),
                        escape(row.registrationNo()),
                        escape(row.hostelName()),
                        escape(row.roomNumber()),
                        escape(row.status()),
                        escape(row.requestedAt() == null ? "" : row.requestedAt().toString()),
                        escape(row.decidedAt() == null ? "" : row.decidedAt().toString())));
                writer.newLine();
            }
        }
        return allocations.size();
    }

    public int exportComplaints(Path outputPath, List<Complaint> complaints) throws IOException {
        prepareParentDirectory(outputPath);
        try (BufferedWriter writer = Files.newBufferedWriter(outputPath, StandardCharsets.UTF_8)) {
            writer.write("id,student_id,category,status,description,admin_response");
            writer.newLine();
            for (Complaint c : complaints) {
                writer.write(String.join(",",
                        String.valueOf(c.id()),
                        String.valueOf(c.studentId()),
                        escape(c.category()),
                        escape(c.status().name()),
                        escape(c.description()),
                        escape(c.adminResponse())));
                writer.newLine();
            }
        }
        return complaints.size();
    }

    public int exportHostelOccupancy(Path outputPath,
                                     List<ReportService.HostelOccupancySummary> summaries)
            throws IOException {
        prepareParentDirectory(outputPath);
        try (BufferedWriter writer = Files.newBufferedWriter(outputPath, StandardCharsets.UTF_8)) {
            writer.write("hostel_id,hostel_name,gender_policy,total_rooms,total_beds,occupied_beds,available_beds,occupancy_pct");
            writer.newLine();
            for (ReportService.HostelOccupancySummary h : summaries) {
                writer.write(String.join(",",
                        String.valueOf(h.hostelId()),
                        escape(h.hostelName()),
                        escape(h.genderPolicy()),
                        String.valueOf(h.totalRooms()),
                        String.valueOf(h.totalBeds()),
                        String.valueOf(h.occupiedBeds()),
                        String.valueOf(h.availableBeds()),
                        String.format(Locale.ROOT, "%.2f", h.occupancyPercentage())));
                writer.newLine();
            }
        }
        return summaries.size();
    }

    public int exportLeaves(Path outputPath, List<LeaveRequest> leaves) throws IOException {
        prepareParentDirectory(outputPath);
        try (BufferedWriter writer = Files.newBufferedWriter(outputPath, StandardCharsets.UTF_8)) {
            writer.write("id,student_id,start_date,end_date,destination,reason,status,admin_remarks,actual_return_date");
            writer.newLine();
            for (LeaveRequest l : leaves) {
                writer.write(String.join(",",
                        String.valueOf(l.id()),
                        String.valueOf(l.studentId()),
                        escape(l.startDate() == null ? "" : l.startDate().toString()),
                        escape(l.endDate() == null ? "" : l.endDate().toString()),
                        escape(l.destination()),
                        escape(l.reason()),
                        escape(l.status().name()),
                        escape(l.adminRemarks()),
                        escape(l.actualReturnDate() == null ? "" : l.actualReturnDate().toString())));
                writer.newLine();
            }
        }
        return leaves.size();
    }

    private void prepareParentDirectory(Path outputPath) throws IOException {
        if (outputPath == null) {
            throw new IOException("Output file path is required.");
        }
        Path parent = outputPath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
    }

    /** Escapes commas, quotes, and newlines for RFC-4180 style CSV output. */
    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
