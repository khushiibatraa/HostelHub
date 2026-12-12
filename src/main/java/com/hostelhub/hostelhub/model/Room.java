package com.hostelhub.model;

public record Room(long id, long hostelId, String roomNumber, String roomType, int capacity, int occupancy) {
    public int availableBeds() { return Math.max(0, capacity - occupancy); }
}
