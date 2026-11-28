package com.localrepair.model;

public enum BookingStatus {
    PENDING,
    ACCEPTED,
    IN_PROGRESS,
    COMPLETED,
    REJECTED,
    CANCELLED;

    public String getDisplayName() {
        return switch (this) {
            case PENDING -> "Pending";
            case ACCEPTED -> "Accepted";
            case IN_PROGRESS -> "In Progress";
            case COMPLETED -> "Completed";
            case REJECTED -> "Rejected";
            case CANCELLED -> "Cancelled";
        };
    }

    public boolean canTransitionTo(BookingStatus next) {
        if (next == null) {
            return false;
        }
        return switch (this) {
            case PENDING -> next == ACCEPTED || next == REJECTED || next == CANCELLED;
            case ACCEPTED -> next == IN_PROGRESS;
            case IN_PROGRESS -> next == COMPLETED;
            case COMPLETED, REJECTED, CANCELLED -> false;
        };
    }

    public static BookingStatus fromDatabase(String value) {
        try {
            return BookingStatus.valueOf(value);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown booking status in the database: " + value);
        }
    }

    public static BookingStatus fromDisplayName(String label) {
        if (label == null) {
            return null;
        }
        for (BookingStatus status : values()) {
            if (status.getDisplayName().equalsIgnoreCase(label)) {
                return status;
            }
        }
        return null;
    }
}
