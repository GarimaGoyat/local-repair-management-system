package com.localrepair.service;

import com.localrepair.dao.BookingDAO;
import com.localrepair.dao.ProviderAvailabilityDAO;
import com.localrepair.exception.ValidationException;
import com.localrepair.model.AvailabilityWindow;
import com.localrepair.model.ServiceProvider;
import com.localrepair.util.DatabaseErrors;
import com.localrepair.util.ValidationUtil;

import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class ProviderAvailabilityService {

    private final ProviderAvailabilityDAO availabilityDAO;
    private final BookingDAO bookingDAO;

    public ProviderAvailabilityService() {
        this(new ProviderAvailabilityDAO(), new BookingDAO());
    }

    public ProviderAvailabilityService(ProviderAvailabilityDAO availabilityDAO, BookingDAO bookingDAO) {
        this.availabilityDAO = availabilityDAO;
        this.bookingDAO = bookingDAO;
    }

    public Map<DayOfWeek, AvailabilityWindow> findWeekly(int providerId) {
        requireProvider(providerId);
        try {
            return availabilityDAO.findWeekly(providerId);
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not load weekly availability.", ex);
        }
    }

    public void saveWeekly(int providerId, Map<DayOfWeek, AvailabilityWindow> schedule) {
        requireProvider(providerId);
        if (schedule == null) {
            throw new ValidationException("Select the days and hours you are available.");
        }
        for (Map.Entry<DayOfWeek, AvailabilityWindow> entry : schedule.entrySet()) {
            AvailabilityWindow window = entry.getValue();
            if (entry.getKey() == null || window == null || window.start() == null || window.end() == null
                    || !window.start().isBefore(window.end())) {
                throw new ValidationException("Each availability window must have a start time before its end time.");
            }
        }
        try {
            availabilityDAO.replaceWeekly(providerId, schedule);
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not save weekly availability.", ex);
        }
    }

    public List<LocalDate> findUnavailableDates(int providerId) {
        requireProvider(providerId);
        try {
            return availabilityDAO.findUnavailableDates(providerId);
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not load unavailable dates.", ex);
        }
    }

    public void addUnavailableDate(int providerId, LocalDate date) {
        requireProvider(providerId);
        if (date == null || date.isBefore(LocalDate.now())) {
            throw new ValidationException("Choose today or a future date to block.");
        }
        try {
            if (bookingDAO.countActiveOnDate(providerId, date) > 0) {
                throw new ValidationException("This date already has active bookings. Resolve them before blocking it.");
            }
            availabilityDAO.addUnavailableDate(providerId, date);
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not add the unavailable date.", ex);
        }
    }

    public void removeUnavailableDate(int providerId, LocalDate date) {
        requireProvider(providerId);
        if (date == null) {
            throw new ValidationException("Select an unavailable date.");
        }
        try {
            availabilityDAO.removeUnavailableDate(providerId, date);
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not remove the unavailable date.", ex);
        }
    }

    public boolean isAvailable(ServiceProvider provider, LocalDate date, LocalTime start) {
        if (provider == null || provider.getProviderId() <= 0) {
            throw new ValidationException("Select a valid service provider.");
        }
        ValidationUtil.requireBookingSlot(date, start);
        if (!provider.isAvailable()) {
            return false;
        }
        int duration = provider.getServiceDurationMinutes();
        LocalTime end = start.plusMinutes(duration);
        if (duration < 15 || duration > 480 || duration % 15 != 0 || !end.isAfter(start)) {
            return false;
        }
        try {
            Optional<AvailabilityWindow> window = availabilityDAO.findWindow(provider.getProviderId(), date.getDayOfWeek());
            if (window.isEmpty()
                    || start.isBefore(window.get().start())
                    || end.isAfter(window.get().end())
                    || availabilityDAO.isDateUnavailable(provider.getProviderId(), date)) {
                return false;
            }
            return !availabilityDAO.hasOverlappingBooking(provider.getProviderId(), date, start, end);
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not check provider availability.", ex);
        }
    }

    public Map<Integer, Boolean> findAvailability(List<ServiceProvider> providers, LocalDate date, LocalTime start) {
        ValidationUtil.requireBookingSlot(date, start);
        if (providers == null) {
            throw new ValidationException("Provider search results are required to check availability.");
        }
        Map<Integer, Boolean> availability = new HashMap<>();
        List<Integer> providerIds = new ArrayList<>();
        for (ServiceProvider provider : providers) {
            if (provider != null && provider.getProviderId() > 0) {
                availability.put(provider.getProviderId(), false);
                providerIds.add(provider.getProviderId());
            }
        }
        try {
            Set<Integer> availableIds = availabilityDAO.findAvailableProviderIds(providerIds, date, start);
            for (int providerId : availableIds) {
                availability.put(providerId, true);
            }
            return availability;
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not check provider availability.", ex);
        }
    }

    private void requireProvider(int providerId) {
        if (providerId <= 0) {
            throw new ValidationException("A valid provider account is required.");
        }
    }
}
