package com.hostelhub.model;

/** Student domain entity. Authentication hashes are intentionally not exposed here. */
public record Student(long id, String fullName, String registrationNumber, String email, String phone,
                      String hostelEligibility, boolean active) {

    public Student(long id, String fullName, String registrationNumber, String email, String phone, boolean active) {
        this(id, fullName, registrationNumber, email, phone, HostelPolicy.ANY, active);
    }
}
