package com.localrepair.model;

import com.localrepair.util.MoneyFormatter;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Snapshot of a booking that can be written as a text receipt and as a serialized file.
 */
public class BookingReceipt implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter ISSUED_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private final int bookingId;
    private final String customerName;
    private final String providerName;
    private final String categoryName;
    private final String appointment;
    private final String duration;
    private final String address;
    private final String problem;
    private final String amount;
    private final String status;
    private final String issuedAt;

    public BookingReceipt(int bookingId, String customerName, String providerName, String categoryName,
                          String appointment, String duration, String address, String problem, String amount, String status,
                          String issuedAt) {
        this.bookingId = bookingId;
        this.customerName = customerName;
        this.providerName = providerName;
        this.categoryName = categoryName;
        this.appointment = appointment;
        this.duration = duration;
        this.address = address;
        this.problem = problem;
        this.amount = amount;
        this.status = status;
        this.issuedAt = issuedAt;
    }

    public static BookingReceipt from(Booking booking) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd MMM yyyy");
        DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("hh:mm a");
        String appointment = "-";
        if (booking.getBookingDate() != null && booking.getBookingTime() != null) {
            appointment = booking.getBookingDate().format(dateFormat) + " at " + booking.getBookingTime().format(timeFormat);
        }
        String status = booking.getStatus() == null ? "-" : booking.getStatus().getDisplayName();
        return new BookingReceipt(
                booking.getId(),
                text(booking.getCustomerName()),
                text(booking.getProviderName()),
                text(booking.getCategoryName()),
                appointment,
                booking.getDurationMinutes() + " minutes",
                text(booking.getAddress()),
                text(booking.getProblemDescription()),
                MoneyFormatter.format(booking.getPrice()),
                status,
                LocalDateTime.now().format(ISSUED_FORMAT));
    }

    public String toText() {
        String line = System.lineSeparator();
        StringBuilder builder = new StringBuilder();
        builder.append("========================================").append(line);
        builder.append("     LOCAL REPAIR SERVICE RECEIPT").append(line);
        builder.append("========================================").append(line);
        builder.append("Receipt No : BK-").append(bookingId).append(line);
        builder.append("Issued     : ").append(issuedAt).append(line);
        builder.append("Customer   : ").append(customerName).append(line);
        builder.append("Provider   : ").append(providerName).append(line);
        builder.append("Category   : ").append(categoryName).append(line);
        builder.append("Appointment: ").append(appointment).append(line);
        builder.append("Duration   : ").append(duration).append(line);
        builder.append("Address    : ").append(address).append(line);
        builder.append("Problem    : ").append(problem).append(line);
        builder.append("Amount     : ").append(amount).append(line);
        builder.append("Status     : ").append(status).append(line);
        builder.append("========================================").append(line);
        builder.append("Thank you for choosing a local service provider.").append(line);
        return builder.toString();
    }

    private static String text(String value) {
        return value == null || value.isBlank() ? "-" : value.trim();
    }

    public int getBookingId() {
        return bookingId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getProviderName() {
        return providerName;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String getAppointment() {
        return appointment;
    }

    public String getDuration() {
        return duration;
    }

    public String getAddress() {
        return address;
    }

    public String getProblem() {
        return problem;
    }

    public String getAmount() {
        return amount;
    }

    public String getStatus() {
        return status;
    }

    public String getIssuedAt() {
        return issuedAt;
    }
}
