package com.hostelhub;

import com.hostelhub.model.LeaveRequest;
import com.hostelhub.model.Student;
import com.hostelhub.util.CsvExporter;
import com.hostelhub.util.CsvImporter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class CsvImportExportTest {

    @TempDir
    Path tempDir;

    @Test
    void csvImporterValidatesRejectsAndDetectsDuplicates() throws IOException {
        Path csv = tempDir.resolve("students.csv");
        Files.writeString(csv, String.join("\n",
                "full_name,registration_no,email,phone,password,hostel_eligibility",
                "Aarav Sharma,REG101,aarav@test.edu,9999999999,StrongPass1,BOYS",
                "Bad Email,REG102,not-an-email,9999999999,StrongPass1,GIRLS",
                "Short Pass,REG103,short@test.edu,9999999999,short,BOYS",
                "Dup In File,REG101,dup@test.edu,9999999999,StrongPass1,BOYS",
                "Existing DB,REG999,existing@test.edu,9999999999,StrongPass1,GIRLS",
                "Bad Policy,REG104,ok@test.edu,9999999999,StrongPass1,COED"
        ));

        List<String> importedRegs = new ArrayList<>();
        AtomicLong seq = new AtomicLong(1);
        CsvImporter importer = new CsvImporter((name, reg, email, phone, pass, elig) -> {
            importedRegs.add(reg);
            return seq.getAndIncrement();
        });

        CsvImporter.ImportResult result = importer.importStudents(
                csv, Set.of("REG999"), Set.of("existing@test.edu"));

        assertEquals(1, result.importedCount());
        assertEquals(2, result.skippedCount());
        assertEquals(3, result.rejectedCount());
        assertEquals(List.of("REG101"), importedRegs);
    }

    @Test
    void csvImporterThrowsWhenFileDoesNotExist() {
        CsvImporter importer = new CsvImporter((a, b, c, d, e, f) -> 1L);
        assertThrows(IOException.class, () -> importer.importStudents(tempDir.resolve("missing.csv")));
    }

    @Test
    void csvExporterWritesStudentsAndLeavesWithProperEscaping() throws IOException {
        CsvExporter exporter = new CsvExporter();

        Path studentsCsv = tempDir.resolve("out/students.csv");
        int count = exporter.exportStudents(studentsCsv, List.of(
                new Student(1L, "Sharma, Aarav", "REG101", "aarav@test.edu", "999", "BOYS", true)));
        assertEquals(1, count);
        String studentContent = Files.readString(studentsCsv);
        assertTrue(studentContent.contains("\"Sharma, Aarav\""));
        assertTrue(studentContent.contains("BOYS"));

        Path leavesCsv = tempDir.resolve("out/leaves.csv");
        int leaveCount = exporter.exportLeaves(leavesCsv, List.of(
                new LeaveRequest(5L, 1L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3),
                        "Mumbai", "Family \"wedding\"", LeaveRequest.Status.APPROVED, "Approved", null)));
        assertEquals(1, leaveCount);
        String leaveContent = Files.readString(leavesCsv);
        assertTrue(leaveContent.contains("\"Family \"\"wedding\"\"\""));
        assertTrue(leaveContent.contains("APPROVED"));
    }
}
