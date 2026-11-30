package com.hostelhub.model;

public record RoomChangeRequest(long id, long studentId, long currentRoomId, long requestedRoomId, String reason, Status status, String adminRemarks) {
    public enum Status { PENDING, APPROVED, REJECTED }
}
