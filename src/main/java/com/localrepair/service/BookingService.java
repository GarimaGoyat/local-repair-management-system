package com.localrepair.service;

import com.localrepair.dao.BookingDAO;
import com.localrepair.dao.ProviderDAO;
import com.localrepair.exception.ValidationException;
import com.localrepair.model.Booking;
import com.localrepair.model.BookingStatus;
import com.localrepair.model.ServiceProvider;
import com.localrepair.util.DatabaseErrors;
import com.localrepair.util.ValidationUtil;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public class BookingService implements BookingWorkflow {

    private final BookingDAO bookingDAO;
    private final ProviderDAO providerDAO;
    private final ProviderAvailabilityService availabilityService;

    public BookingService() {
        this(new BookingDAO(), new ProviderDAO(), new ProviderAvailabilityService());
    }

    public BookingService(BookingDAO bookingDAO, ProviderDAO providerDAO) {
        this(bookingDAO, providerDAO, new ProviderAvailabilityService());
    }

    public BookingService(BookingDAO bookingDAO, ProviderDAO providerDAO,
                          ProviderAvailabilityService availabilityService) {
        this.bookingDAO = bookingDAO;
        this.providerDAO = providerDAO;
        this.availabilityService = availabilityService;
    }

    @Override
    public Booking createBooking(int customerId, int providerId, LocalDate date, LocalTime time,
                                 String address, String problem) {
        if (customerId <= 0 || providerId <= 0) {
            throw new ValidationException("Select a valid customer and service provider.");
        }
        ValidationUtil.requireBookingSlot(date, time);
        String cleanAddress = ValidationUtil.requireAddress(address);
        String cleanProblem = ValidationUtil.requireProblem(problem);
        try {
            ServiceProvider provider = providerDAO.findById(providerId)
                    .orElseThrow(() -> new ValidationException("The selected service provider was not found."));
            if (!provider.isAvailable()) {
                throw new ValidationException("The selected service provider is not currently available.");
            }
            if (!availabilityService.isAvailable(provider, date, time)) {
                throw new ValidationException("The provider is unavailable for that appointment time. Search again and choose another slot.");
            }
            BigDecimal price = provider.getServicePrice();
            if (price == null || price.signum() <= 0) {
                throw new ValidationException("The selected provider does not have a valid service price.");
            }
            Booking booking = new Booking(customerId, providerId, provider.getCategoryId(), date, time,
                    cleanAddress, cleanProblem, price);
            booking.setDurationMinutes(provider.getServiceDurationMinutes());
            booking.setId(bookingDAO.insert(booking));
            return bookingDAO.findById(booking.getId())
                    .orElseThrow(() -> new ValidationException("The booking was created but could not be reloaded."));
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not create the booking.", ex);
        }
    }

    @Override
    public void acceptBooking(int bookingId, int providerId) {
        transitionForProvider(bookingId, providerId, BookingStatus.ACCEPTED);
    }

    @Override
    public void rejectBooking(int bookingId, int providerId) {
        transitionForProvider(bookingId, providerId, BookingStatus.REJECTED);
    }

    @Override
    public void startBooking(int bookingId, int providerId) {
        transitionForProvider(bookingId, providerId, BookingStatus.IN_PROGRESS);
    }

    @Override
    public void completeBooking(int bookingId, int providerId) {
        transitionForProvider(bookingId, providerId, BookingStatus.COMPLETED);
    }

    @Override
    public void cancelBooking(int bookingId, int customerId) {
        if (customerId <= 0) {
            throw new ValidationException("A valid customer account is required.");
        }
        transition(bookingId, BookingStatus.CANCELLED, booking -> BookingRules.requireCustomerCancel(booking, customerId));
    }

    public List<Booking> findCustomerBookings(int customerId, BookingStatus status) {
        if (customerId <= 0) {
            throw new ValidationException("A valid customer account is required.");
        }
        try {
            return bookingDAO.findByCustomer(customerId, status);
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not load your bookings.", ex);
        }
    }

    public List<Booking> findProviderBookings(int providerId, BookingStatus status) {
        if (providerId <= 0) {
            throw new ValidationException("A valid provider account is required.");
        }
        try {
            return bookingDAO.findByProvider(providerId, status);
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not load provider bookings.", ex);
        }
    }

    public List<Booking> findAllBookings() {
        try {
            return bookingDAO.findAll();
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not load bookings.", ex);
        }
    }

    private void transitionForProvider(int bookingId, int providerId, BookingStatus next) {
        if (providerId <= 0) {
            throw new ValidationException("A valid provider account is required.");
        }
        transition(bookingId, next, booking -> BookingRules.requireProviderAction(booking, providerId, next));
    }

    private void transition(int bookingId, BookingStatus next, BookingCheck check) {
        if (bookingId <= 0) {
            throw new ValidationException("Select a valid booking.");
        }
        try {
            Optional<Booking> result = bookingDAO.findById(bookingId);
            Booking booking = result.orElseThrow(() -> new ValidationException("The booking was not found."));
            check.validate(booking);
            if (!bookingDAO.updateStatus(bookingId, booking.getStatus(), next)) {
                throw new ValidationException("The booking changed before your update was saved. Refresh and try again.");
            }
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not update the booking status.", ex);
        }
    }

    @FunctionalInterface
    private interface BookingCheck {
        void validate(Booking booking);
    }
}
