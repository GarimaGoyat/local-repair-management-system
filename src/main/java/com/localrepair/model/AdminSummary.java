package com.localrepair.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class AdminSummary {

    private final int totalCustomers;
    private final int totalProviders;
    private final int totalBookings;
    private final int pending;
    private final int accepted;
    private final int inProgress;
    private final int completed;
    private final int rejected;
    private final int cancelled;
    private final BigDecimal revenue;
    private final Map<String, BigDecimal> revenueByCategory;
    private final List<Booking> recentBookings;

    public AdminSummary(int totalCustomers, int totalProviders, int totalBookings, int pending, int accepted,
                        int inProgress, int completed, int rejected, int cancelled, BigDecimal revenue,
                        Map<String, BigDecimal> revenueByCategory, List<Booking> recentBookings) {
        this.totalCustomers = totalCustomers;
        this.totalProviders = totalProviders;
        this.totalBookings = totalBookings;
        this.pending = pending;
        this.accepted = accepted;
        this.inProgress = inProgress;
        this.completed = completed;
        this.rejected = rejected;
        this.cancelled = cancelled;
        this.revenue = revenue;
        this.revenueByCategory = revenueByCategory;
        this.recentBookings = recentBookings;
    }

    public int getTotalCustomers() {
        return totalCustomers;
    }

    public int getTotalProviders() {
        return totalProviders;
    }

    public int getTotalBookings() {
        return totalBookings;
    }

    public int getPending() {
        return pending;
    }

    public int getAccepted() {
        return accepted;
    }

    public int getInProgress() {
        return inProgress;
    }

    public int getCompleted() {
        return completed;
    }

    public int getRejected() {
        return rejected;
    }

    public int getCancelled() {
        return cancelled;
    }

    public BigDecimal getRevenue() {
        return revenue;
    }

    public Map<String, BigDecimal> getRevenueByCategory() {
        return revenueByCategory;
    }

    public List<Booking> getRecentBookings() {
        return recentBookings;
    }
}
