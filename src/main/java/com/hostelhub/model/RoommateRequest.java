package com.hostelhub.model;

public record RoommateRequest(long id, long senderId, long receiverId, Status status) {
    public enum Status { PENDING, ACCEPTED, REJECTED }
}
