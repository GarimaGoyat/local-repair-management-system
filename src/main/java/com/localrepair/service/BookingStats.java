package com.localrepair.service;

import com.localrepair.model.Booking;
import com.localrepair.model.BookingStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class BookingStats {

    private BookingStats() {
    }

    public static Map<BookingStatus, Integer> countByStatus(List<Booking> bookings) {
        Map<BookingStatus, Integer> counts = new EnumMap<>(BookingStatus.class);
        for (BookingStatus status : BookingStatus.values()) {
            counts.put(status, 0);
        }
        if (bookings == null) {
            return counts;
        }
        for (Booking booking : bookings) {
            if (booking.getStatus() != null) {
                counts.put(booking.getStatus(), counts.get(booking.getStatus()) + 1);
            }
        }
        return counts;
    }

    public static int count(Map<BookingStatus, Integer> counts, BookingStatus... statuses) {
        int total = 0;
        if (counts == null) {
            return 0;
        }
        for (BookingStatus status : statuses) {
            total += counts.getOrDefault(status, 0);
        }
        return total;
    }

    public static BigDecimal completedEarnings(List<Booking> bookings) {
        BigDecimal total = BigDecimal.ZERO;
        if (bookings != null) {
            for (Booking booking : bookings) {
                if (booking.getStatus() == BookingStatus.COMPLETED && booking.getPrice() != null) {
                    total = total.add(booking.getPrice());
                }
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }
}
