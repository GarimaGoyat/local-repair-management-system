package com.localrepair.model;

public enum UserRole {
    CUSTOMER,
    PROVIDER,
    ADMIN;

    public String getDisplayName() {
        return switch (this) {
            case CUSTOMER -> "Customer";
            case PROVIDER -> "Service Provider";
            case ADMIN -> "Administrator";
        };
    }

    public static UserRole fromDatabase(String value) {
        try {
            return UserRole.valueOf(value);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown user role in the database: " + value);
        }
    }
}
