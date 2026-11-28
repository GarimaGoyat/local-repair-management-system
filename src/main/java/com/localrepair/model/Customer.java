package com.localrepair.model;

public class Customer extends User {

    public Customer() {
        super(UserRole.CUSTOMER);
    }

    @Override
    public String getDashboardTitle() {
        return "Customer Dashboard";
    }
}
