package com.hostelhub.util;

import com.hostelhub.model.HostelPolicy;
import com.hostelhub.service.HostelService;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Imports student records from CSV files using character streams with
 * row validation, duplicate checking, and per-row error reporting.
 */
public class CsvImporter {

    @FunctionalInterface
    public interface StudentSink {
        long register(String name, String registrationNumber, String email,
                      String phone, String password, String hostelEligibility) throws SQLException;
    }

    public record ImportResult(int importedCount, int skippedCount, int rejectedCount, List<String> messages) {
    }

    private final StudentSink studentSink;

    public CsvImporter() {
        HostelService service = new HostelService();
        this.studentSink = service::register;
    }

    public CsvImporter(StudentSink studentSink) {
        this.studentSink = studentSink;
    }

    public ImportResult importStudents(Path csvPath) throws IOException {
        return importStudents(csvPath, Set.of(), Set.of());
    }

    public ImportResult importStudents(Path csvPath,
                                       Set<String> existingRegNumbers,
                                       Set<String> existingEmails) throws IOException {
        if (csvPath == null || !Files.exists(csvPath) || !Files.isRegularFile(csvPath)) {
            throw new IOException("CSV file not found: " + csvPath);
        }
        if (!Files.isReadable(csvPath)) {
            throw new IOException("CSV file is not readable: " + csvPath);
        }

        Set<String> seenRegNumbers = new HashSet<>();
        for (String reg : existingRegNumbers) {
            if (reg != null) {
                seenRegNumbers.add(reg.trim().toLowerCase(Locale.ROOT));
            }
        }
        Set<String> seenEmails = new HashSet<>();
        for (String email : existingEmails) {
            if (email != null) {
                seenEmails.add(email.trim().toLowerCase(Locale.ROOT));
            }
        }

        int imported = 0;
        int skipped = 0;
        int rejected = 0;
        List<String> messages = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8)) {
            String line;
            int rowNumber = 0;
            while ((line = reader.readLine()) != null) {
                rowNumber++;
                if (line.isBlank()) {
                    continue;
                }
                List<String> columns = parseCsvLine(line);
                if (rowNumber == 1 && isHeaderRow(columns)) {
                    continue;
                }

                if (columns.size() < 5 || columns.size() > 6) {
                    rejected++;
                    messages.add("Row " + rowNumber + " [REJECTED]: Expected 5 or 6 columns "
                            + "(full_name,registration_no,email,phone,password,hostel_eligibility), found "
                            + columns.size());
                    continue;
                }

                String name = columns.get(0).trim();
                String regNo = columns.get(1).trim();
                String email = columns.get(2).trim().toLowerCase(Locale.ROOT);
                String phone = columns.get(3).trim();
                String password = columns.get(4).trim();
                String eligibilityRaw = columns.size() == 6 && !columns.get(5).isBlank()
                        ? columns.get(5).trim()
                        : HostelPolicy.ANY;

                if (name.isBlank() || regNo.isBlank() || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                    rejected++;
                    messages.add("Row " + rowNumber + " [REJECTED]: Missing name/registration_no or invalid email.");
                    continue;
                }
                if (password.length() < 8) {
                    rejected++;
                    messages.add("Row " + rowNumber + " [REJECTED]: Password must be at least 8 characters.");
                    continue;
                }

                String eligibility;
                try {
                    eligibility = HostelPolicy.normalize(eligibilityRaw);
                } catch (IllegalArgumentException e) {
                    rejected++;
                    messages.add("Row " + rowNumber + " [REJECTED]: " + e.getMessage());
                    continue;
                }

                String regKey = regNo.toLowerCase(Locale.ROOT);
                if (seenRegNumbers.contains(regKey) || seenEmails.contains(email)) {
                    skipped++;
                    messages.add("Row " + rowNumber + " [SKIPPED]: Duplicate registration number or email ("
                            + regNo + " / " + email + ").");
                    continue;
                }

                try {
                    studentSink.register(name, regNo, email, phone, password, eligibility);
                    seenRegNumbers.add(regKey);
                    seenEmails.add(email);
                    imported++;
                } catch (SQLException e) {
                    String msg = e.getMessage() == null ? "Database error" : e.getMessage();
                    if (msg.toLowerCase(Locale.ROOT).contains("duplicate")) {
                        skipped++;
                        messages.add("Row " + rowNumber + " [SKIPPED]: Duplicate record in database (" + regNo + ").");
                    } else {
                        rejected++;
                        messages.add("Row " + rowNumber + " [REJECTED]: " + msg);
                    }
                } catch (IllegalArgumentException e) {
                    rejected++;
                    messages.add("Row " + rowNumber + " [REJECTED]: " + e.getMessage());
                }
            }
        }

        return new ImportResult(imported, skipped, rejected, messages);
    }

    private boolean isHeaderRow(List<String> columns) {
        if (columns.isEmpty()) {
            return false;
        }
        String first = columns.get(0).trim().toLowerCase(Locale.ROOT);
        return first.equals("full_name") || first.equals("name");
    }

    /** Parses a single CSV line supporting quoted values and escaped double-quotes. */
    public static List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields;
    }
}
