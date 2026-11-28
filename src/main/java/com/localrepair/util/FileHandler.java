package com.localrepair.util;

import com.localrepair.model.Booking;
import com.localrepair.model.BookingReceipt;

import java.awt.Desktop;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class FileHandler {

    private final Path baseDir;

    public FileHandler() {
        this(Path.of("reports"));
    }

    public FileHandler(Path baseDir) {
        this.baseDir = baseDir;
    }

    public ReceiptFiles saveReceipt(Booking booking) throws IOException {
        BookingReceipt receipt = BookingReceipt.from(booking);
        Path folder = baseDir.resolve("receipts");
        Files.createDirectories(folder);
        Path textFile = folder.resolve("booking-" + booking.getId() + ".txt");
        Path serializedFile = folder.resolve("booking-" + booking.getId() + ".ser");
        Files.writeString(textFile, receipt.toText(), StandardCharsets.UTF_8);
        try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(serializedFile))) {
            output.writeObject(receipt);
        }
        return new ReceiptFiles(textFile, serializedFile);
    }

    public BookingReceipt readSerializedReceipt(Path file) throws IOException {
        try (ObjectInputStream input = new ObjectInputStream(Files.newInputStream(file))) {
            Object value = input.readObject();
            if (value instanceof BookingReceipt receipt) {
                return receipt;
            }
            throw new IOException("The file does not contain a booking receipt.");
        } catch (ClassNotFoundException ex) {
            throw new IOException("Could not read the serialized receipt.", ex);
        }
    }

    public Path exportBookings(List<Booking> bookings) throws IOException {
        Files.createDirectories(baseDir);
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path file = baseDir.resolve("bookings-report-" + timestamp + ".csv");
        StringBuilder csv = new StringBuilder();
        csv.append('\uFEFF');
        csv.append("Booking ID,Customer,Provider,Category,Booking Date,Booking Time,Duration Minutes,Address,Problem Description,Price,Status,Created At");
        csv.append(System.lineSeparator());
        for (Booking booking : bookings) {
            csv.append(csvField(String.valueOf(booking.getId()))).append(',');
            csv.append(csvField(booking.getCustomerName())).append(',');
            csv.append(csvField(booking.getProviderName())).append(',');
            csv.append(csvField(booking.getCategoryName())).append(',');
            csv.append(csvField(booking.getBookingDate() == null ? "" : booking.getBookingDate().toString())).append(',');
            csv.append(csvField(booking.getBookingTime() == null ? "" : booking.getBookingTime().toString())).append(',');
            csv.append(csvField(String.valueOf(booking.getDurationMinutes()))).append(',');
            csv.append(csvField(booking.getAddress())).append(',');
            csv.append(csvField(booking.getProblemDescription())).append(',');
            csv.append(csvField(MoneyFormatter.plain(booking.getPrice()))).append(',');
            csv.append(csvField(booking.getStatus() == null ? "" : booking.getStatus().name())).append(',');
            csv.append(csvField(booking.getCreatedAt() == null ? "" : booking.getCreatedAt().toString()));
            csv.append(System.lineSeparator());
        }
        Files.writeString(file, csv.toString(), StandardCharsets.UTF_8);
        return file;
    }

    public void openReportsFolder() throws IOException {
        Files.createDirectories(baseDir);
        Path folder = baseDir.toAbsolutePath();
        if (!Desktop.isDesktopSupported()) {
            throw new IOException("Open this folder manually: " + folder);
        }
        Desktop.getDesktop().open(folder.toFile());
    }

    private String csvField(String value) {
        String safe = value == null ? "" : value;
        safe = safe.replace("\r\n", " ").replace("\n", " ").replace("\r", " ");
        if (safe.startsWith("=") || safe.startsWith("+") || safe.startsWith("-") || safe.startsWith("@")) {
            safe = "'" + safe;
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    public static final class ReceiptFiles {
        private final Path textFile;
        private final Path serializedFile;

        public ReceiptFiles(Path textFile, Path serializedFile) {
            this.textFile = textFile;
            this.serializedFile = serializedFile;
        }

        public Path getTextFile() {
            return textFile;
        }

        public Path getSerializedFile() {
            return serializedFile;
        }
    }
}
