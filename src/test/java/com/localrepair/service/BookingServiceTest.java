package com.localrepair.service;

import com.localrepair.dao.BookingDAO;
import com.localrepair.dao.ProviderDAO;
import com.localrepair.exception.ValidationException;
import com.localrepair.model.Booking;
import com.localrepair.model.BookingStatus;
import com.localrepair.model.ServiceProvider;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingServiceTest {

    @Test
    void completesBookingUsingTheFullProviderWorkflow() {
        FakeBookingDAO bookings = new FakeBookingDAO();
        BookingService service = service(bookings);

        Booking created = service.createBooking(10, 20, LocalDate.now().plusDays(1), LocalTime.of(10, 0),
                "12 Main Street", "Kitchen light stopped working");
        service.acceptBooking(created.getId(), 20);
        service.startBooking(created.getId(), 20);
        service.completeBooking(created.getId(), 20);

        assertEquals(BookingStatus.COMPLETED, bookings.booking.getStatus());
        assertEquals(new BigDecimal("450.00"), bookings.booking.getPrice());
        assertEquals(7, bookings.booking.getCategoryId());
        assertEquals(90, bookings.booking.getDurationMinutes());
    }

    @Test
    void rejectsWrongProviderAndSupportsPendingRejectionAndCustomerCancellation() {
        FakeBookingDAO bookings = new FakeBookingDAO();
        BookingService service = service(bookings);
        Booking rejected = service.createBooking(10, 20, LocalDate.now().plusDays(1), LocalTime.of(10, 0),
                "12 Main Street", "Kitchen light stopped working");

        assertThrows(ValidationException.class, () -> service.acceptBooking(rejected.getId(), 99));
        service.rejectBooking(rejected.getId(), 20);
        assertEquals(BookingStatus.REJECTED, bookings.booking.getStatus());

        Booking cancelled = service.createBooking(11, 20, LocalDate.now().plusDays(1), LocalTime.of(11, 0),
                "34 Main Street", "Bathroom tap continues to leak");
        assertThrows(ValidationException.class, () -> service.cancelBooking(cancelled.getId(), 10));
        service.cancelBooking(cancelled.getId(), 11);
        assertEquals(BookingStatus.CANCELLED, bookings.booking.getStatus());
    }

    @Test
    void refusesToCreateBookingWhenTheRequestedSlotIsUnavailable() {
        FakeBookingDAO bookings = new FakeBookingDAO();
        BookingService service = service(bookings, false);

        assertThrows(ValidationException.class, () -> service.createBooking(10, 20,
                LocalDate.now().plusDays(1), LocalTime.of(10, 0),
                "12 Main Street", "Kitchen light stopped working"));
        assertNull(bookings.booking);
    }

    private BookingService service(FakeBookingDAO bookings) {
        return service(bookings, true);
    }

    private BookingService service(FakeBookingDAO bookings, boolean slotAvailable) {
        ServiceProvider provider = new ServiceProvider();
        provider.setProviderId(20);
        provider.setCategoryId(7);
        provider.setServicePrice(new BigDecimal("450.00"));
        provider.setServiceDurationMinutes(90);
        provider.setAvailable(true);
        ProviderDAO providers = new ProviderDAO() {
            @Override
            public Optional<ServiceProvider> findById(int id) {
                return id == provider.getProviderId() ? Optional.of(provider) : Optional.empty();
            }
        };
        ProviderAvailabilityService availability = new ProviderAvailabilityService() {
            @Override
            public boolean isAvailable(ServiceProvider candidate, LocalDate date, LocalTime time) {
                return slotAvailable;
            }
        };
        return new BookingService(bookings, providers, availability);
    }

    private static final class FakeBookingDAO extends BookingDAO {
        private Booking booking;
        private int nextId = 1;

        @Override
        public int insert(Booking newBooking) {
            booking = newBooking;
            booking.setId(nextId++);
            return booking.getId();
        }

        @Override
        public Optional<Booking> findById(int id) {
            return booking != null && booking.getId() == id ? Optional.of(booking) : Optional.empty();
        }

        @Override
        public boolean updateStatus(int id, BookingStatus expected, BookingStatus next) throws SQLException {
            if (booking == null || booking.getId() != id || booking.getStatus() != expected) {
                return false;
            }
            booking.setStatus(next);
            return true;
        }
    }
}
