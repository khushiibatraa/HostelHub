package com.hostelhub.concurrency;

import java.util.ArrayDeque;
import java.util.Queue;

/** A small fixed-size queue for the producer-consumer demonstration. */
public final class BoundedTaskQueue<T> {

    private final Queue<T> tasks = new ArrayDeque<>();
    private final int capacity;
    private boolean closed;

    public BoundedTaskQueue(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Queue capacity must be positive.");
        }
        this.capacity = capacity;
    }

    public synchronized void put(T task) throws InterruptedException {
        while (tasks.size() == capacity && !closed) {
            wait();
        }
        if (closed) {
            throw new IllegalStateException("Queue is closed.");
        }

        tasks.add(task);
        notifyAll();
    }

    public synchronized T take() throws InterruptedException {
        while (tasks.isEmpty() && !closed) {
            wait();
        }

        T nextTask = tasks.poll();
        notifyAll();
        return nextTask;
    }

    public synchronized void close() {
        closed = true;
        notifyAll();
    }
}
