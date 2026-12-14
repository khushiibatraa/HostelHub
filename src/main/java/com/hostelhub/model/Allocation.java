package com.hostelhub.model;

import java.time.LocalDateTime;

public record Allocation(long id, long studentId, long roomId, Status status, LocalDateTime requestedAt, LocalDateTime decidedAt) {
    public enum Status { PENDING, APPROVED, REJECTED, CANCELLED, VACATED }
}
