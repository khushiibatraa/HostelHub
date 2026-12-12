package com.hostelhub;

import com.hostelhub.model.HostelPolicy;
import com.hostelhub.model.LeaveRequest;
import com.hostelhub.service.LeaveService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class HostelPolicyAndLeaveTest {

    @Test
    void hostelPolicyNormalizationValidatesAndUppercases() {
        assertEquals("BOYS", HostelPolicy.normalize(" boys "));
        assertEquals("GIRLS", HostelPolicy.normalize("Girls"));
        assertEquals("ANY", HostelPolicy.normalize("any"));
        assertThrows(IllegalArgumentException.class, () -> HostelPolicy.normalize("COED"));
        assertThrows(IllegalArgumentException.class, () -> HostelPolicy.normalize("  "));
    }

    @Test
    void hostelCompatibilityEnforcesBoysGirlsSeparation() {
        assertTrue(HostelPolicy.isHostelCompatible("BOYS", "BOYS"));
        assertTrue(HostelPolicy.isHostelCompatible("BOYS", "ANY"));
        assertFalse(HostelPolicy.isHostelCompatible("BOYS", "GIRLS"));

        assertTrue(HostelPolicy.isHostelCompatible("GIRLS", "GIRLS"));
        assertTrue(HostelPolicy.isHostelCompatible("GIRLS", "ANY"));
        assertFalse(HostelPolicy.isHostelCompatible("GIRLS", "BOYS"));

        assertTrue(HostelPolicy.isHostelCompatible("ANY", "ANY"));
        assertFalse(HostelPolicy.isHostelCompatible("ANY", "BOYS"));
        assertFalse(HostelPolicy.isHostelCompatible("ANY", "GIRLS"));
    }

    @Test
    void roommateCompatibilityRequiresMatchingEligibility() {
        assertTrue(HostelPolicy.areStudentsCompatibleForRoommate("BOYS", "BOYS"));
        assertTrue(HostelPolicy.areStudentsCompatibleForRoommate("GIRLS", "GIRLS"));
        assertTrue(HostelPolicy.areStudentsCompatibleForRoommate("ANY", "ANY"));
        assertFalse(HostelPolicy.areStudentsCompatibleForRoommate("BOYS", "GIRLS"));
        assertFalse(HostelPolicy.areStudentsCompatibleForRoommate("BOYS", "ANY"));
        assertFalse(HostelPolicy.areStudentsCompatibleForRoommate("GIRLS", "ANY"));
    }

    @Test
    void leaveValidationRejectsInvalidDatesAndBlankFields() {
        LocalDate start = LocalDate.of(2026, 12, 20);
        LocalDate end = LocalDate.of(2026, 12, 22);
        assertDoesNotThrow(() -> LeaveService.validateLeaveInput(start, end, "Home", "Family visit"));
        assertDoesNotThrow(() -> LeaveService.validateLeaveInput(start, start, "Home", "One day"));

        assertThrows(IllegalArgumentException.class,
                () -> LeaveService.validateLeaveInput(end, start, "Home", "Invalid range"));
        assertThrows(IllegalArgumentException.class,
                () -> LeaveService.validateLeaveInput(start, end, " ", "Reason"));
        assertThrows(IllegalArgumentException.class,
                () -> LeaveService.validateLeaveInput(start, end, "Home", ""));
    }

    @Test
    void leaveOverdueAndDurationWorkCorrectly() {
        LeaveRequest approved = new LeaveRequest(
                1L, 10L,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5),
                "Delhi", "Conference", LeaveRequest.Status.APPROVED, "OK", null);

        assertEquals(5, approved.durationDays());
        assertFalse(approved.isOverdue(LocalDate.of(2026, 12, 5)));
        assertTrue(approved.isOverdue(LocalDate.of(2026, 12, 6)));

        LeaveRequest completed = new LeaveRequest(
                2L, 10L,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5),
                "Delhi", "Conference", LeaveRequest.Status.COMPLETED, "OK",
                LocalDate.of(2026, 12, 5));
        assertFalse(completed.isOverdue(LocalDate.of(2026, 12, 10)));
    }
}
