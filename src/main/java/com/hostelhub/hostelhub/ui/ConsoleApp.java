package com.hostelhub.ui;

import com.hostelhub.concurrency.BoundedTaskQueue;
import com.hostelhub.concurrency.RoomCapacity;
import com.hostelhub.dao.ReportDao;
import com.hostelhub.dao.StudentDao;
import com.hostelhub.model.HostelPolicy;
import com.hostelhub.model.LeaveRequest;
import com.hostelhub.model.Student;
import com.hostelhub.service.HarmonyMatchService;
import com.hostelhub.service.HostelService;
import com.hostelhub.service.LeaveService;
import com.hostelhub.service.ReportService;
import com.hostelhub.util.CsvExporter;
import com.hostelhub.util.CsvImporter;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Terminal menus. All persistence and policy decisions are delegated to services/DAOs. */
public final class ConsoleApp {
    private final Scanner in = new Scanner(System.in);
    private final HostelService service = new HostelService();
    private final LeaveService leaveService = new LeaveService();
    private final ReportService reportService = new ReportService();
    private final StudentDao studentDao = new StudentDao();
    private final ReportDao reportDao = new ReportDao();
    private final CsvImporter csvImporter = new CsvImporter();
    private final CsvExporter csvExporter = new CsvExporter();

    private String read(String prompt) {
        System.out.print(prompt);
        return in.nextLine().trim();
    }

    private int number(String prompt) {
        try {
            return Integer.parseInt(read(prompt));
        } catch (NumberFormatException e) {
            System.out.println("Enter a valid whole number.");
            return -1;
        }
    }

    @FunctionalInterface
    private interface Checked {
        void run() throws Exception;
    }

    private void safe(Checked action) {
        try {
            action.run();
        } catch (SQLException | IllegalArgumentException e) {
            System.out.println("Operation failed: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Unexpected error: " + e.getMessage());
        }
    }

    public void run() {
        while (true) {
            System.out.println("\n==================================================\n"
                    + "                  HOSTELHUB\n"
                    + "       SMART HOSTEL MANAGEMENT SYSTEM\n"
                    + "==================================================\n"
                    + "1. Student Portal\n2. Admin Portal\n3. Exit");
            int choice = number("Enter your choice: ");
            if (choice == 1) {
                studentEntry();
            } else if (choice == 2) {
                adminEntry();
            } else if (choice == 3) {
                return;
            } else {
                System.out.println("Choose 1, 2 or 3.");
            }
        }
    }

    private void studentEntry() {
        while (true) {
            System.out.println("\n=============== STUDENT PORTAL ===============\n"
                    + "1. Register\n2. Login\n3. Back");
            int choice = number("Enter your choice: ");
            if (choice == 1) {
                safe(() -> registerStudent());
            } else if (choice == 2) {
                String user = read("Email or registration number: ");
                String password = read("Password: ");
                safe(() -> loginStudent(user, password));
            } else if (choice == 3) {
                return;
            } else {
                System.out.println("Invalid choice.");
            }
        }
    }

    private void registerStudent() throws SQLException {
        String name = read("Full name: ");
        String registrationNumber = read("Registration number: ");
        String email = read("Email: ");
        String phone = read("Phone: ");
        String password = read("Password (8+ chars): ");
        String eligibility = read("Hostel eligibility (BOYS/GIRLS/ANY, blank for ANY): ");
        if (eligibility.isBlank()) {
            eligibility = HostelPolicy.ANY;
        }

        long id = service.register(name, registrationNumber, email, phone, password, eligibility);
        System.out.println("Registered. Student ID: " + id);
    }

    private void loginStudent(String username, String password) throws SQLException {
        long studentId = service.login(username, password);
        if (studentId < 0) {
            System.out.println("Invalid credentials.");
            return;
        }
        studentDashboard(studentId);
    }

    private void studentDashboard(long id) {
        while (true) {
            System.out.println("\n=============== STUDENT DASHBOARD ===============\n"
                    + "1. View profile\n2. Browse hostels and rooms\n"
                    + "3. Request room allocation\n4. View my allocation\n"
                    + "5. Vacate room\n6. HarmonyMatch preferences and roommate suggestions\n"
                    + "7. Roommate requests\n8. Submit complaint\n9. View complaints\n"
                    + "10. Request room change\n11. View room change requests\n"
                    + "12. Update profile\n13. Change password\n"
                    + "14. Cancel pending allocation request\n15. Leave management\n16. Logout");
            int choice = number("Enter your choice: ");
            if (choice == 1) safe(() -> System.out.println(service.profile(id)));
            else if (choice == 2) safe(() -> browseRooms());
            else if (choice == 3) safe(() -> service.request(id, number("Room ID: ")));
            else if (choice == 4) safe(() -> service.allocations(id));
            else if (choice == 5) safe(() -> service.vacate(id));
            else if (choice == 6) harmonyMenu(id);
            else if (choice == 7) roommateMenu(id);
            else if (choice == 8) safe(() -> service.complaint(id, read("Category (Maintenance/Electrical/Plumbing/Cleanliness/Wi-Fi/Other): "), read("Description: ")));
            else if (choice == 9) safe(() -> service.complaints(id));
            else if (choice == 10) safe(() -> service.changeRequest(id, number("Requested room ID: "), read("Reason: ")));
            else if (choice == 11) safe(() -> service.changeRequests(id));
            else if (choice == 12) safe(() -> service.updateProfile(id, read("Full name: "), read("Email: "), read("Phone: ")));
            else if (choice == 13) safe(() -> service.changePassword(id, read("Current password: "), read("New password (8+ chars): ")));
            else if (choice == 14) safe(() -> service.cancelAllocation(id, number("Pending request ID: ")));
            else if (choice == 15) leaveStudentMenu(id);
            else if (choice == 16) return; else System.out.println("Invalid choice.");
        }
    }

    private void harmonyMenu(long id) {
        safe(() -> {
            System.out.println("Options:\n"
                    + "Sleep: early sleeper / moderate / night owl\n"
                    + "Study: silent study / occasional group study / frequent group study\n"
                    + "Wake: early / moderate / late\n"
                    + "Cleanliness: very clean / moderately clean / relaxed\n"
                    + "Noise: silence / low noise / comfortable with noise");
            var p = new HarmonyMatchService.Preferences(read("Sleep: "), read("Study: "), read("Wake time: "), read("Cleanliness: "), read("Noise: "));
            service.preferences(id, p.sleep(), p.study(), p.wake(), p.cleanliness(), p.noise());
            service.potentialRoommates(id);
            String target = read("Student ID to send a request (blank to skip): ");
            if (!target.isBlank()) service.sendRoommateRequest(id, Long.parseLong(target));
        });
    }

    private void browseRooms() throws SQLException {
        service.browseHostels();
        String hostelName = read("Hostel name filter (blank for all): ");
        String roomType = read("Room type filter (blank for all): ");
        boolean availableOnly = read("Available rooms only? (y/n): ").equalsIgnoreCase("y");
        service.rooms(hostelName, roomType, availableOnly);
    }

    private void roommateMenu(long id) {
        while (true) {
            System.out.println("1. View sent/received requests\n2. Accept/reject incoming request\n3. Back");
            int choice = number("Choice: ");
            if (choice == 1) safe(() -> service.roommateRequests(id));
            else if (choice == 2) safe(() -> service.respondRoommate(id, number("Request ID: "), read("Accept? (y/n): ").equalsIgnoreCase("y")));
            else return;
        }
    }

    private void adminEntry() {
        String user = read("Admin username: "), password = read("Admin password: ");
        safe(() -> { if (!service.adminLogin(user, password)) System.out.println("Invalid admin credentials."); else adminDashboard(); });
    }

    private void adminDashboard() {
        while (true) {
            System.out.println("\n================ ADMIN DASHBOARD ================\n"
                    + "1. Dashboard statistics\n2. Manage students\n3. Manage hostels\n"
                    + "4. Manage rooms\n5. Allocation requests\n6. Manage complaints\n"
                    + "7. Room change requests\n8. Reports & Analytics\n"
                    + "9. Multithreading demonstration\n"
                    + "10. Producer-consumer / Executor demonstration\n"
                    + "11. Manage leave requests\n12. CSV Import / Export\n13. Logout");
            int choice = number("Enter your choice: ");
            if (choice == 1) safe(service::adminDashboard);
            else if (choice == 2) studentAdminMenu();
            else if (choice == 3) hostelMenu();
            else if (choice == 4) roomMenu();
            else if (choice == 5) allocationMenu();
            else if (choice == 6) complaintMenu();
            else if (choice == 7) roomChangeMenu();
            else if (choice == 8) reportsMenu();
            else if (choice == 9) capacityDemo();
            else if (choice == 10) producerConsumerDemo();
            else if (choice == 11) leaveAdminMenu();
            else if (choice == 12) csvMenu();
            else if (choice == 13) return; else System.out.println("Invalid choice.");
        }
    }

    private void studentAdminMenu() {
        while (true) {
            System.out.println("1. Search students\n2. Update student information\n"
                    + "3. Deactivate student\n4. Assign hostel eligibility\n5. Back");
            int choice = number("Choice: ");
            if (choice == 1) safe(() -> service.students(read("Name or registration number: ")));
            else if (choice == 2) safe(() -> service.updateStudent(number("Student ID: "), read("Full name: "), read("Email: "), read("Phone: ")));
            else if (choice == 3) safe(() -> service.deactivateStudent(number("Student ID: ")));
            else if (choice == 4) safe(() -> service.assignHostelEligibility(number("Student ID: "), read("Eligibility (BOYS/GIRLS/ANY): ")));
            else return;
        }
    }
    private void hostelMenu() {
        while (true) {
            System.out.println("1. List hostels\n2. Add hostel\n3. Update hostel\n4. Delete hostel\n5. Back"); int choice = number("Choice: ");
            if (choice == 1) safe(service::hostels);
            else if (choice == 2) safe(() -> service.addHostel(read("Name: "), read("Address: "), read("Gender policy (BOYS/GIRLS/ANY): ")));
            else if (choice == 3) safe(() -> service.updateHostel(number("Hostel ID: "), read("Name: "), read("Address: "), read("Gender policy (BOYS/GIRLS/ANY): ")));
            else if (choice == 4) safe(() -> service.deleteHostel(number("Hostel ID: ")));
            else return;
        }
    }
    private void roomMenu() {
        while (true) {
            System.out.println("1. List/filter rooms\n2. Add room\n3. Update room details\n4. Delete room\n5. Back");
            int choice = number("Choice: ");
            if (choice == 1) safe(() -> browseRooms());
            else if (choice == 2) safe(() -> service.addRoom(number("Hostel ID: "), read("Room number: "), read("Room type: "), number("Capacity: ")));
            else if (choice == 3) safe(() -> service.updateRoomDetails(number("Room ID: "), read("Room number: "), read("Room type: "), number("Capacity: ")));
            else if (choice == 4) safe(() -> service.deleteRoom(number("Room ID: ")));
            else return;
        }
    }
    private void allocationMenu() {
        while (true) {
            System.out.println("1. List pending requests\n2. Approve/reject request\n3. View allocation history\n4. Back"); int choice = number("Choice: ");
            if (choice == 1) safe(service::pending);
            else if (choice == 2) safe(() -> service.decide(number("Request ID: "), read("Approve? (y/n): ").equalsIgnoreCase("y")));
            else if (choice == 3) safe(service::allAllocations);
            else return;
        }
    }
    private void complaintMenu() {
        while (true) {
            System.out.println("1. List complaints\n2. Update status and response\n3. Back"); int choice = number("Choice: ");
            if (choice == 1) safe(service::complaintsAdmin);
            else if (choice == 2) safe(() -> updateComplaint());
            else return;
        }
    }

    private void updateComplaint() throws SQLException {
        long complaintId = number("Complaint ID: ");
        String status = read("Status (SUBMITTED/IN_PROGRESS/RESOLVED/REJECTED): ")
                .toUpperCase();
        String response = read("Administrator response: ");
        service.updateComplaint(complaintId, status, response);
    }
    private void roomChangeMenu() {
        while (true) {
            System.out.println("1. List room change requests\n2. Approve/reject request\n3. Back"); int choice = number("Choice: ");
            if (choice == 1) safe(service::roomChangesAdmin);
            else if (choice == 2) safe(() -> service.decideRoomChange(number("Request ID: "), read("Approve? (y/n): ").equalsIgnoreCase("y"), read("Administrator remarks: ")));
            else return;
        }
    }

    private void capacityDemo() {
        RoomCapacity room = new RoomCapacity(1, 0); CountDownLatch start = new CountDownLatch(1);
        Runnable task = () -> {
            try {
                start.await();
                String result = room.allocate() ? "SUCCEEDED" : "REJECTED";
                System.out.println(Thread.currentThread().getName() + " allocation: " + result);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };
        Thread first = new Thread(task, "Admin-1"), second = new Thread(task, "Admin-2"); first.start(); second.start(); start.countDown();
        try { first.join(); second.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        System.out.println("Final occupancy: " + room.occupants() + "/1");
    }
    private void producerConsumerDemo() {
        BoundedTaskQueue<String> queue = new BoundedTaskQueue<>(2);
        Thread consumer = new Thread(() -> {
            try {
                String task;
                while ((task = queue.take()) != null) {
                    System.out.println("Processed: " + task);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        consumer.start();
        try {
            queue.put("Occupancy report"); queue.put("Complaint summary"); queue.close(); consumer.join();
            ExecutorService executor = Executors.newSingleThreadExecutor();
            try { Future<String> future = executor.submit(() -> "Background hostel report ready"); System.out.println(future.get()); }
            finally { executor.shutdown(); if (!executor.awaitTermination(5, TimeUnit.SECONDS)) executor.shutdownNow(); }
        } catch (InterruptedException e) { Thread.currentThread().interrupt(); System.out.println("Demo interrupted: " + e.getMessage()); }
        catch (ExecutionException e) { System.out.println("Report task failed: " + e.getCause().getMessage()); }
    }

    private LocalDate parseDate(String prompt, boolean allowBlankForToday) {
        String text = read(prompt);
        if (allowBlankForToday && text.isBlank()) {
            return LocalDate.now();
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid date format. Use YYYY-MM-DD.");
        }
    }

    private void printLeaveList(List<LeaveRequest> leaves) {
        if (leaves.isEmpty()) {
            System.out.println("No leave records found.");
            return;
        }
        LocalDate today = LocalDate.now();
        for (LeaveRequest l : leaves) {
            String overdueTag = l.isOverdue(today) ? " [OVERDUE]" : "";
            System.out.printf("#%d student=%d | %s to %s (%d days) | dest=%s | status=%s%s | return=%s | remarks=%s%n",
                    l.id(), l.studentId(), l.startDate(), l.endDate(), l.durationDays(),
                    l.destination(), l.status(), overdueTag,
                    l.actualReturnDate() == null ? "-" : l.actualReturnDate(),
                    l.adminRemarks() == null ? "-" : l.adminRemarks());
        }
    }

    private void leaveStudentMenu(long studentId) {
        while (true) {
            System.out.println("\n--- Leave Management ---\n"
                    + "1. Apply for leave\n2. View my leave history\n"
                    + "3. Cancel pending leave request\n4. Record my actual return\n5. Back");
            int choice = number("Choice: ");
            if (choice == 1) {
                safe(() -> {
                    LocalDate start = parseDate("Start date (YYYY-MM-DD): ", false);
                    LocalDate end = parseDate("End date (YYYY-MM-DD): ", false);
                    String destination = read("Destination: ");
                    String reason = read("Reason: ");
                    LeaveRequest created = leaveService.applyForLeave(studentId, start, end, destination, reason);
                    System.out.println("Leave request submitted. ID: " + created.id());
                });
            } else if (choice == 2) {
                safe(() -> printLeaveList(leaveService.getStudentLeaves(studentId)));
            } else if (choice == 3) {
                safe(() -> {
                    leaveService.cancelPendingLeave(studentId, number("Pending leave ID: "));
                    System.out.println("Leave request cancelled.");
                });
            } else if (choice == 4) {
                safe(() -> {
                    long leaveId = number("Approved leave ID: ");
                    LocalDate returnDate = parseDate("Actual return date (YYYY-MM-DD, blank for today): ", true);
                    leaveService.recordStudentReturn(studentId, leaveId, returnDate);
                    System.out.println("Return recorded. Leave marked COMPLETED.");
                });
            } else {
                return;
            }
        }
    }

    private void leaveAdminMenu() {
        while (true) {
            System.out.println("\n--- Admin Leave Management ---\n"
                    + "1. View all leave requests\n2. View pending leave requests\n"
                    + "3. Approve / reject leave request\n4. View currently approved & overdue leaves\n"
                    + "5. Record student return\n6. Back");
            int choice = number("Choice: ");
            if (choice == 1) {
                safe(() -> printLeaveList(leaveService.getAllLeaves()));
            } else if (choice == 2) {
                safe(() -> printLeaveList(leaveService.getLeavesByStatus(LeaveRequest.Status.PENDING)));
            } else if (choice == 3) {
                safe(() -> {
                    long leaveId = number("Leave request ID: ");
                    boolean approve = read("Approve? (y/n): ").equalsIgnoreCase("y");
                    String remarks = read("Admin remarks: ");
                    leaveService.decideLeave(leaveId, approve, remarks);
                    System.out.println("Leave request " + (approve ? "APPROVED." : "REJECTED."));
                });
            } else if (choice == 4) {
                safe(() -> {
                    System.out.println("Currently approved leaves:");
                    printLeaveList(leaveService.getLeavesByStatus(LeaveRequest.Status.APPROVED));
                    System.out.println("Overdue leaves (past end date):");
                    printLeaveList(leaveService.getOverdueLeaves(LocalDate.now()));
                });
            } else if (choice == 5) {
                safe(() -> {
                    long leaveId = number("Approved leave ID: ");
                    LocalDate returnDate = parseDate("Actual return date (YYYY-MM-DD, blank for today): ", true);
                    leaveService.recordAdminReturn(leaveId, returnDate);
                    System.out.println("Student return recorded.");
                });
            } else {
                return;
            }
        }
    }

    private void reportsMenu() {
        while (true) {
            System.out.println("\n--- Reports & Analytics (Stream API) ---\n"
                    + "1. Hostel occupancy report\n2. Students grouped by hostel\n"
                    + "3. Complaints grouped by status\n4. Leave reports & overdue returns\n"
                    + "5. Full SQL summary report\n6. Back");
            int choice = number("Choice: ");
            if (choice == 1) {
                safe(() -> {
                    var rows = reportService.getHostelOccupancyReport();
                    for (var r : rows) {
                        System.out.printf("%s (%s) | rooms=%d | beds=%d/%d | available=%d | occupancy=%.1f%%%n",
                                r.hostelName(), r.genderPolicy(), r.totalRooms(),
                                r.occupiedBeds(), r.totalBeds(), r.availableBeds(), r.occupancyPercentage());
                    }
                });
            } else if (choice == 2) {
                safe(() -> {
                    Map<String, List<Student>> grouped = reportService.getStudentsGroupedByHostel();
                    grouped.forEach((hostel, list) -> {
                        System.out.println("[" + hostel + "] (" + list.size() + " students)");
                        list.forEach(s -> System.out.printf("  - %s (%s) | eligibility=%s%n",
                                s.fullName(), s.registrationNumber(), s.hostelEligibility()));
                    });
                });
            } else if (choice == 3) {
                safe(() -> {
                    var counts = reportService.getComplaintsGroupedByStatus();
                    if (counts.isEmpty()) {
                        System.out.println("No complaints found.");
                    } else {
                        counts.forEach((status, count) -> System.out.println(status + ": " + count));
                    }
                });
            } else if (choice == 4) {
                safe(() -> {
                    var analytics = reportService.getLeaveReport(LocalDate.now());
                    System.out.println("Leave counts by status: " + analytics.countsByStatus());
                    System.out.printf("Average planned leave duration: %.1f days%n", analytics.averageLeaveDays());
                    System.out.println("Overdue returns (" + analytics.overdueLeaves().size() + "):");
                    printLeaveList(analytics.overdueLeaves());
                });
            } else if (choice == 5) {
                safe(service::reports);
            } else {
                return;
            }
        }
    }

    private void csvMenu() {
        while (true) {
            System.out.println("\n--- CSV Import / Export ---\n"
                    + "1. Import students from CSV\n2. Export students to CSV\n"
                    + "3. Export allocations to CSV\n4. Export complaints to CSV\n"
                    + "5. Export hostel occupancy to CSV\n6. Export leave records to CSV\n7. Back");
            int choice = number("Choice: ");
            if (choice == 1) {
                safe(() -> {
                    Path path = Path.of(read("Input CSV path (e.g. data/students_sample.csv): "));
                    CsvImporter.ImportResult result = csvImporter.importStudents(path);
                    System.out.printf("Import finished: imported=%d, skipped=%d, rejected=%d%n",
                            result.importedCount(), result.skippedCount(), result.rejectedCount());
                    result.messages().forEach(System.out::println);
                });
            } else if (choice == 2) {
                safe(() -> exportFile(read("Output CSV path: "), p -> csvExporter.exportStudents(p, studentDao.findAll())));
            } else if (choice == 3) {
                safe(() -> exportFile(read("Output CSV path: "), p -> csvExporter.exportAllocations(p, reportDao.findAllAllocationsForExport())));
            } else if (choice == 4) {
                safe(() -> exportFile(read("Output CSV path: "), p -> csvExporter.exportComplaints(p, reportDao.findAllComplaints())));
            } else if (choice == 5) {
                safe(() -> exportFile(read("Output CSV path: "), p -> csvExporter.exportHostelOccupancy(p, reportService.getHostelOccupancyReport())));
            } else if (choice == 6) {
                safe(() -> exportFile(read("Output CSV path: "), p -> csvExporter.exportLeaves(p, leaveService.getAllLeaves())));
            } else {
                return;
            }
        }
    }

    @FunctionalInterface
    private interface ExportAction {
        int run(Path path) throws SQLException, IOException;
    }

    private void exportFile(String pathText, ExportAction action) throws SQLException, IOException {
        if (pathText.isBlank()) {
            throw new IllegalArgumentException("Output file path is required.");
        }
        Path path = Path.of(pathText);
        int count = action.run(path);
        System.out.println("Exported " + count + " record(s) to " + path.toAbsolutePath());
    }
}
