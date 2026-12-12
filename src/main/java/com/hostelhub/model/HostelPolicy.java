package com.hostelhub.model;

import java.util.Locale;

/**
 * Defines valid hostel gender policies / student hostel eligibilities
 * and enforces compatibility rules across allocations, room changes, and HarmonyMatch.
 */
public final class HostelPolicy {

    public static final String BOYS = "BOYS";
    public static final String GIRLS = "GIRLS";
    public static final String ANY = "ANY";

    private HostelPolicy() {
    }

    /** Normalizes and validates a policy or eligibility string (BOYS, GIRLS, or ANY). */
    public static String normalize(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Hostel policy/eligibility must be BOYS, GIRLS, or ANY.");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!BOYS.equals(normalized) && !GIRLS.equals(normalized) && !ANY.equals(normalized)) {
            throw new IllegalArgumentException("Invalid hostel policy/eligibility '" + value + "'. Use BOYS, GIRLS, or ANY.");
        }
        return normalized;
    }

    /** Returns true if a student with the given eligibility can be allocated to a hostel with the given policy. */
    public static boolean isHostelCompatible(String studentEligibility, String hostelGenderPolicy) {
        String eligibility = normalize(studentEligibility);
        String policy = normalize(hostelGenderPolicy);
        if (ANY.equals(policy)) {
            return true;
        }
        return policy.equals(eligibility);
    }

    /** Returns true if two students can see each other in HarmonyMatch and send roommate requests. */
    public static boolean areStudentsCompatibleForRoommate(String firstEligibility, String secondEligibility) {
        String first = normalize(firstEligibility);
        String second = normalize(secondEligibility);
        return first.equals(second);
    }
}
