package com.localrepair.model;

public class Admin extends User {

    public Admin() {
        super(UserRole.ADMIN);
    }

    @Override
    public String getDashboardTitle() {
        return "Admin Dashboard";
    }

    @Override
    public String getWelcomeMessage() {
        String name = getName();
        if (name == null || name.isBlank()) {
            return "Administrator";
        }
        return name + "  |  Administrator";
    }
}
