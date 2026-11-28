package com.localrepair.model;

import java.math.BigDecimal;
import java.util.List;

public class ProviderSummary {

    private final int pendingRequests;
    private final int activeJobs;
    private final int completedJobs;
    private final BigDecimal earnings;
    private final List<Booking> recent;

    public ProviderSummary(int pendingRequests, int activeJobs, int completedJobs, BigDecimal earnings, List<Booking> recent) {
        this.pendingRequests = pendingRequests;
        this.activeJobs = activeJobs;
        this.completedJobs = completedJobs;
        this.earnings = earnings;
        this.recent = recent;
    }

    public int getPendingRequests() {
        return pendingRequests;
    }

    public int getActiveJobs() {
        return activeJobs;
    }

    public int getCompletedJobs() {
        return completedJobs;
    }

    public BigDecimal getEarnings() {
        return earnings;
    }

    public List<Booking> getRecent() {
        return recent;
    }
}
