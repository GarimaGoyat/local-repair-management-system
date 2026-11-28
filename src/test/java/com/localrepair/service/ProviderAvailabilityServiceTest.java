package com.localrepair.service;

import com.localrepair.dao.BookingDAO;
import com.localrepair.dao.ProviderAvailabilityDAO;
import com.localrepair.exception.ValidationException;
import com.localrepair.model.AvailabilityWindow;
import com.localrepair.model.ServiceProvider;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProviderAvailabilityServiceTest {

    @Test
    void acceptsOnlySlotsInsideWeeklyHoursWithNoConflictingBooking() {
        LocalDate date = LocalDate.now().plusDays(1);
        ServiceProvider provider = provider();
        FakeAvailabilityDAO dao = new FakeAvailabilityDAO();
        ProviderAvailabilityService service = new ProviderAvailabilityService(dao, new BookingDAO());

        assertTrue(service.isAvailable(provider, date, LocalTime.of(10, 0)));
        assertFalse(service.isAvailable(provider, date, LocalTime.of(16, 30)));

        dao.overlappingBooking = true;
        assertFalse(service.isAvailable(provider, date, LocalTime.of(10, 0)));
    }

    @Test
    void rejectsBlockedDatesAndProvidersNotAcceptingBookings() {
        LocalDate date = LocalDate.now().plusDays(1);
        ServiceProvider provider = provider();
        FakeAvailabilityDAO dao = new FakeAvailabilityDAO();
        ProviderAvailabilityService service = new ProviderAvailabilityService(dao, new BookingDAO());

        dao.unavailableDate = true;
        assertFalse(service.isAvailable(provider, date, LocalTime.of(10, 0)));

        dao.unavailableDate = false;
        provider.setAvailable(false);
        assertFalse(service.isAvailable(provider, date, LocalTime.of(10, 0)));
    }

    @Test
    void rejectsPastAppointmentSlots() {
        ProviderAvailabilityService service = new ProviderAvailabilityService(new FakeAvailabilityDAO(), new BookingDAO());
        assertThrows(ValidationException.class,
                () -> service.isAvailable(provider(), LocalDate.now().minusDays(1), LocalTime.NOON));
    }

    private ServiceProvider provider() {
        ServiceProvider provider = new ServiceProvider();
        provider.setProviderId(20);
        provider.setAvailable(true);
        provider.setServiceDurationMinutes(60);
        return provider;
    }

    private static final class FakeAvailabilityDAO extends ProviderAvailabilityDAO {
        private boolean unavailableDate;
        private boolean overlappingBooking;

        @Override
        public Optional<AvailabilityWindow> findWindow(int providerId, java.time.DayOfWeek day) {
            return Optional.of(new AvailabilityWindow(LocalTime.of(9, 0), LocalTime.of(17, 0)));
        }

        @Override
        public boolean isDateUnavailable(int providerId, LocalDate date) {
            return unavailableDate;
        }

        @Override
        public boolean hasOverlappingBooking(int providerId, LocalDate date, LocalTime start, LocalTime end) {
            return overlappingBooking;
        }
    }
}
