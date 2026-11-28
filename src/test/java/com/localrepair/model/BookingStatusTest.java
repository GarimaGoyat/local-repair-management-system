package com.localrepair.model;

import com.localrepair.exception.ValidationException;
import com.localrepair.service.BookingRules;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingStatusTest {

    @Test
    void allowsOnlyTheDefinedBookingWorkflow() {
        assertDoesNotThrow(() -> BookingRules.requireTransition(BookingStatus.PENDING, BookingStatus.ACCEPTED));
        assertDoesNotThrow(() -> BookingRules.requireTransition(BookingStatus.ACCEPTED, BookingStatus.IN_PROGRESS));
        assertDoesNotThrow(() -> BookingRules.requireTransition(BookingStatus.IN_PROGRESS, BookingStatus.COMPLETED));
        assertDoesNotThrow(() -> BookingRules.requireTransition(BookingStatus.PENDING, BookingStatus.REJECTED));
        assertDoesNotThrow(() -> BookingRules.requireTransition(BookingStatus.PENDING, BookingStatus.CANCELLED));
        assertThrows(ValidationException.class,
                () -> BookingRules.requireTransition(BookingStatus.PENDING, BookingStatus.COMPLETED));
        assertThrows(ValidationException.class,
                () -> BookingRules.requireTransition(BookingStatus.COMPLETED, BookingStatus.CANCELLED));
    }

    @Test
    void restrictsProviderAndCustomerActionsToTheirOwnPendingBooking() {
        Booking booking = new Booking();
        booking.setProviderId(20);
        booking.setCustomerId(10);
        booking.setStatus(BookingStatus.PENDING);

        assertDoesNotThrow(() -> BookingRules.requireProviderAction(booking, 20, BookingStatus.ACCEPTED));
        assertThrows(ValidationException.class,
                () -> BookingRules.requireProviderAction(booking, 21, BookingStatus.ACCEPTED));
        assertDoesNotThrow(() -> BookingRules.requireCustomerCancel(booking, 10));
        assertThrows(ValidationException.class,
                () -> BookingRules.requireCustomerCancel(booking, 11));

        booking.setStatus(BookingStatus.ACCEPTED);
        assertThrows(ValidationException.class,
                () -> BookingRules.requireCustomerCancel(booking, 10));
    }
}
