package com.localrepair.service;

import com.localrepair.exception.ValidationException;
import com.localrepair.model.Booking;
import com.localrepair.model.BookingStatus;

/**
 * Booking rules that do not need the database. Screens and BookingService both rely on these checks.
 */
public final class BookingRules {

    private BookingRules() {
    }

    public static void requireTransition(BookingStatus current, BookingStatus next) {
        if (current == null || !current.canTransitionTo(next)) {
            String from = current == null ? "unknown" : current.getDisplayName();
            String to = next == null ? "unknown" : next.getDisplayName();
            throw new ValidationException("A booking that is " + from + " cannot be changed to " + to + ".");
        }
    }

    public static void requireProviderAction(Booking booking, int providerId, BookingStatus next) {
        if (booking.getProviderId() != providerId) {
            throw new ValidationException("You can update only bookings assigned to you.");
        }
        requireTransition(booking.getStatus(), next);
    }

    public static void requireCustomerCancel(Booking booking, int customerId) {
        if (booking.getCustomerId() != customerId) {
            throw new ValidationException("You can cancel only your own bookings.");
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ValidationException("Only pending bookings can be cancelled.");
        }
    }
}
