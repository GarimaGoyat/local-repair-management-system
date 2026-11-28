package com.localrepair.util;

import com.localrepair.exception.ValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;

public final class ValidationUtil {

    private ValidationUtil() {
    }

    public static String requireName(String value) {
        String name = value == null ? "" : value.trim();
        if (!name.matches("[A-Za-z][A-Za-z .'-]{1,99}")) {
            throw new ValidationException("Enter a valid name using letters (2 to 100 characters).");
        }
        return name;
    }

    public static String requireEmail(String value) {
        String email = value == null ? "" : value.trim().toLowerCase();
        if (!email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new ValidationException("Enter a valid email address.");
        }
        return email;
    }

    public static String requirePassword(String value) {
        if (value == null || value.length() < 6 || value.length() > 64) {
            throw new ValidationException("Password must be between 6 and 64 characters.");
        }
        return value;
    }

    public static String requirePhone(String value) {
        String phone = value == null ? "" : value.trim();
        if (!phone.matches("[6-9][0-9]{9}")) {
            throw new ValidationException("Enter a valid 10-digit mobile number starting with 6, 7, 8 or 9.");
        }
        return phone;
    }

    public static String requireAddress(String value) {
        String address = value == null ? "" : value.trim();
        if (address.length() < 5 || address.length() > 255) {
            throw new ValidationException("Address must be between 5 and 255 characters.");
        }
        return address;
    }

    public static String requireProblem(String value) {
        String problem = value == null ? "" : value.trim();
        if (problem.length() < 10 || problem.length() > 1000) {
            throw new ValidationException("Problem description must be between 10 and 1000 characters.");
        }
        return problem;
    }

    public static String requireCategoryName(String value) {
        String name = value == null ? "" : value.trim();
        if (name.length() < 3 || name.length() > 100) {
            throw new ValidationException("Category name must be between 3 and 100 characters.");
        }
        return name;
    }

    public static String optionalText(String value, int maxLength, String label) {
        String text = value == null ? "" : value.trim();
        if (text.length() > maxLength) {
            throw new ValidationException(label + " must be at most " + maxLength + " characters.");
        }
        return text;
    }

    public static int parseExperience(String value) {
        if (value == null || value.isBlank()) {
            throw new ValidationException("Enter years of experience.");
        }
        try {
            int years = Integer.parseInt(value.trim());
            if (years < 0 || years > 60) {
                throw new ValidationException("Experience must be between 0 and 60 years.");
            }
            return years;
        } catch (NumberFormatException ex) {
            throw new ValidationException("Experience must be a whole number of years.");
        }
    }

    public static int parseServiceDuration(String value) {
        if (value == null || value.isBlank()) {
            throw new ValidationException("Enter a service duration in minutes.");
        }
        try {
            int minutes = Integer.parseInt(value.trim());
            if (minutes < 15 || minutes > 480 || minutes % 15 != 0) {
                throw new ValidationException("Service duration must be 15 to 480 minutes in 15-minute increments.");
            }
            return minutes;
        } catch (NumberFormatException ex) {
            throw new ValidationException("Service duration must be a whole number of minutes.");
        }
    }

    public static BigDecimal parsePrice(String value) {
        if (value == null || value.isBlank()) {
            throw new ValidationException("Enter a valid price.");
        }
        try {
            BigDecimal price = new BigDecimal(value.trim());
            if (price.scale() > 2) {
                throw new ValidationException("Price can have at most two decimal places.");
            }
            if (price.compareTo(BigDecimal.ZERO) <= 0 || price.compareTo(new BigDecimal("100000")) > 0) {
                throw new ValidationException("Price must be greater than 0 and at most 100000.");
            }
            return price.setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException ex) {
            throw new ValidationException("Price must be a number, for example 350 or 350.50.");
        }
    }

    public static void requireBookingSlot(LocalDate date, LocalTime time) {
        if (date == null || time == null) {
            throw new ValidationException("Select both a booking date and a time.");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new ValidationException("Booking date cannot be in the past.");
        }
        if (date.isEqual(LocalDate.now()) && !time.isAfter(LocalTime.now())) {
            throw new ValidationException("For a booking today, choose a time later than now.");
        }
    }
}
