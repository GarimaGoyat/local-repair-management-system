package com.localrepair.util;

import com.localrepair.exception.DatabaseException;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;

public final class DatabaseErrors {

    private DatabaseErrors() {
    }

    public static DatabaseException from(String action, SQLException ex) {
        LoggerUtil.error(action, ex);
        String message = ex.getMessage() == null ? "" : ex.getMessage();
        if (message.contains("Access denied") || message.contains("DB_PASSWORD") || message.contains("does not exist yet")
                || message.contains("not reachable")) {
            return new DatabaseException(message, ex);
        }
        if (ex instanceof SQLIntegrityConstraintViolationException || message.contains("Duplicate entry")) {
            return new DatabaseException("That value is already used. Email addresses and category names must be unique.", ex);
        }
        if (message.contains("Unknown database") || message.contains("doesn't exist")) {
            return new DatabaseException("The database tables are missing. Execute database/database.sql in MySQL Workbench.", ex);
        }
        String detail = message.length() > 180 ? message.substring(0, 180) : message;
        return new DatabaseException(action + " " + detail, ex);
    }
}
