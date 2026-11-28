package com.localrepair.service;

import com.localrepair.model.Booking;

import java.time.LocalDate;
import java.time.LocalTime;

public interface BookingWorkflow {

    Booking createBooking(int customerId, int providerId, LocalDate date, LocalTime time, String address, String problem);

    void acceptBooking(int bookingId, int providerId);

    void rejectBooking(int bookingId, int providerId);

    void startBooking(int bookingId, int providerId);

    void completeBooking(int bookingId, int providerId);

    void cancelBooking(int bookingId, int customerId);
}
