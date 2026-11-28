package com.localrepair.service;

import com.localrepair.model.Booking;
import com.localrepair.model.BookingStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BookingStatsTest {

    @Test
    void countsStatusesAndOnlyIncludesCompletedEarnings() {
        Booking first = booking(BookingStatus.COMPLETED, "125.50");
        Booking second = booking(BookingStatus.COMPLETED, "74.50");
        Booking pending = booking(BookingStatus.PENDING, "800.00");

        Map<BookingStatus, Integer> counts = BookingStats.countByStatus(List.of(first, second, pending));

        assertEquals(2, counts.get(BookingStatus.COMPLETED));
        assertEquals(1, counts.get(BookingStatus.PENDING));
        assertEquals(new BigDecimal("200.00"), BookingStats.completedEarnings(List.of(first, second, pending)));
    }

    private Booking booking(BookingStatus status, String price) {
        Booking booking = new Booking();
        booking.setStatus(status);
        booking.setPrice(new BigDecimal(price));
        return booking;
    }
}
