package com.hostelhub.concurrency;

/** Shared in-memory room used to show why allocation needs synchronization. */
public final class RoomCapacity {

    private final int capacity;
    private int occupants;

    public RoomCapacity(int capacity, int currentOccupants) {
        if (capacity < 1 || currentOccupants < 0 || currentOccupants > capacity) {
            throw new IllegalArgumentException("Room occupancy must be within its capacity.");
        }
        this.capacity = capacity;
        this.occupants = currentOccupants;
    }

    /** Only one thread can check capacity and increment occupancy at a time. */
    public synchronized boolean allocate() {
        if (occupants >= capacity) {
            return false;
        }
        occupants++;
        return true;
    }

    public synchronized int occupants() {
        return occupants;
    }
}
