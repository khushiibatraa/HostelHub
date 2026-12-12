package com.hostelhub.service;

import com.hostelhub.dao.LeaveDao;
import com.hostelhub.dao.StudentDao;
import com.hostelhub.model.LeaveRequest;
import com.hostelhub.model.Student;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Business rules and validation for student leave management. */
public class LeaveService {

    private final LeaveDao leaveDao;
    private final StudentDao studentDao;

    public LeaveService() {
        this(new LeaveDao(), new StudentDao());
    }

    public LeaveService(LeaveDao leaveDao, StudentDao studentDao) {
        this.leaveDao = leaveDao;
        this.studentDao = studentDao;
    }

    /** Validates inputs and submits a new PENDING leave request. */
    public LeaveRequest applyForLeave(long studentId, LocalDate startDate, LocalDate endDate,
                                      String destination, String reason) throws SQLException {
        validateLeaveInput(startDate, endDate, destination, reason);
        Student student = studentDao.findById(studentId)
                .orElseThrow(() -> new SQLException("Student not found."));
        if (!student.active()) {
            throw new SQLException("Inactive students cannot apply for leave.");
        }

        LeaveRequest request = new LeaveRequest(
                0L, studentId, startDate, endDate,
                destination.trim(), reason.trim(),
                LeaveRequest.Status.PENDING, null, null);
        return leaveDao.save(request);
    }

    public static void validateLeaveInput(LocalDate startDate, LocalDate endDate,
                                          String destination, String reason) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Start date and end date are required.");
        }
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date cannot be before start date.");
        }
        if (destination == null || destination.isBlank()) {
            throw new IllegalArgumentException("Destination is required.");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Reason is required.");
        }
    }

    public List<LeaveRequest> getStudentLeaves(long studentId) throws SQLException {
        return leaveDao.findByStudentId(studentId);
    }

    public void cancelPendingLeave(long studentId, long leaveId) throws SQLException {
        if (leaveId <= 0) {
            throw new IllegalArgumentException("Enter a valid leave request ID.");
        }
        leaveDao.cancelPending(studentId, leaveId);
    }

    public void recordStudentReturn(long studentId, long leaveId, LocalDate actualReturnDate)
            throws SQLException {
        if (leaveId <= 0) {
            throw new IllegalArgumentException("Enter a valid leave request ID.");
        }
        LocalDate returnDate = actualReturnDate == null ? LocalDate.now() : actualReturnDate;
        leaveDao.recordReturn(leaveId, studentId, returnDate);
    }

    public List<LeaveRequest> getAllLeaves() throws SQLException {
        return leaveDao.findAll();
    }

    public List<LeaveRequest> getLeavesByStatus(LeaveRequest.Status status) throws SQLException {
        return leaveDao.findByStatus(status);
    }

    public List<LeaveRequest> getOverdueLeaves(LocalDate today) throws SQLException {
        return leaveDao.findOverdue(today == null ? LocalDate.now() : today);
    }

    public void decideLeave(long leaveId, boolean approve, String remarks) throws SQLException {
        if (leaveId <= 0) {
            throw new IllegalArgumentException("Enter a valid leave request ID.");
        }
        String cleanRemarks = remarks == null ? "" : remarks.trim();
        leaveDao.decide(leaveId, approve, cleanRemarks);
    }

    public void recordAdminReturn(long leaveId, LocalDate actualReturnDate) throws SQLException {
        if (leaveId <= 0) {
            throw new IllegalArgumentException("Enter a valid leave request ID.");
        }
        LocalDate returnDate = actualReturnDate == null ? LocalDate.now() : actualReturnDate;
        leaveDao.recordReturn(leaveId, null, returnDate);
    }
}
