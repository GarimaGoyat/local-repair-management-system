package com.localrepair.util;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class LoggerUtil {

    private static final Path LOG_FILE = Path.of("logs", "application.log");
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Object LOCK = new Object();

    private LoggerUtil() {
    }

    public static void info(String message) {
        write("INFO", message);
    }

    public static void error(String message, Throwable error) {
        String text = message == null ? "" : message;
        if (error != null) {
            StringWriter writer = new StringWriter();
            error.printStackTrace(new PrintWriter(writer));
            text = text + System.lineSeparator() + writer;
        }
        write("ERROR", text);
    }

    private static void write(String level, String message) {
        String line = LocalDateTime.now().format(FORMAT) + " [" + level + "] " + message + System.lineSeparator();
        synchronized (LOCK) {
            try {
                Files.createDirectories(LOG_FILE.getParent());
                Files.writeString(LOG_FILE, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException ex) {
                System.err.println("Could not write the log file: " + ex.getMessage());
            }
        }
    }
}
