package com.localrepair.model;

import java.time.LocalDateTime;

/**
 * Base account for every person who can sign in.
 * Customer, ServiceProvider and Admin extend this class.
 */
public abstract class User {

    private int id;
    private String name;
    private String email;
    private String passwordHash;
    private String phone;
    private String address;
    private UserRole role;
    private LocalDateTime createdAt;

    protected User(UserRole role) {
        this.role = role;
    }

    public static User create(UserRole role) {
        return switch (role) {
            case CUSTOMER -> new Customer();
            case PROVIDER -> new ServiceProvider();
            case ADMIN -> new Admin();
        };
    }

    public abstract String getDashboardTitle();

    public String getWelcomeMessage() {
        return name == null ? "" : name;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return name + " (" + role.getDisplayName() + ")";
    }
}
