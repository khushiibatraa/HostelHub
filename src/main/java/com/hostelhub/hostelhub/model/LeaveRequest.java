package com.hostelhub.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Domain record representing a student leave request and its lifecycle status. */
public record LeaveRequest(
        long id,
        long studentId,
        LocalDate startDate,
        LocalDate endDate,
        String destination,
        String reason,
        Status status,
        String adminRemarks,
        LocalDate actualReturnDate) {

    public enum Status {
        PENDING, APPROVED, REJECTED, CANCELLED, COMPLETED
    }

    /** Returns true if the leave is currently approved and its expected end date has passed. */
    public boolean isOverdue(LocalDate today) {
        return status == Status.APPROVED && endDate != null && endDate.isBefore(today);
    }

    /** Returns the inclusive duration of the planned leave in days. */
    public long durationDays() {
        if (startDate == null || endDate == null) {
            return 0;
        }
        return ChronoUnit.DAYS.between(startDate, endDate) + 1;
    }
}
