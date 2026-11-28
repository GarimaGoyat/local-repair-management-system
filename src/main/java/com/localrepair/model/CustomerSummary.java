package com.localrepair.model;

import java.util.List;

public class CustomerSummary {

    private final int total;
    private final int pending;
    private final int active;
    private final int completed;
    private final List<Booking> recent;

    public CustomerSummary(int total, int pending, int active, int completed, List<Booking> recent) {
        this.total = total;
        this.pending = pending;
        this.active = active;
        this.completed = completed;
        this.recent = recent;
    }

    public int getTotal() {
        return total;
    }

    public int getPending() {
        return pending;
    }

    public int getActive() {
        return active;
    }

    public int getCompleted() {
        return completed;
    }

    public List<Booking> getRecent() {
        return recent;
    }
}
