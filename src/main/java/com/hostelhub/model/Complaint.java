package com.hostelhub.model;

public record Complaint(long id, long studentId, String category, String description, Status status, String adminResponse) {
    public enum Status { SUBMITTED, IN_PROGRESS, RESOLVED, REJECTED }
}
