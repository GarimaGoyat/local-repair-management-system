package com.localrepair.model;

import java.math.BigDecimal;

public class ServiceProvider extends User {

    private int providerId;
    private int categoryId;
    private String categoryName;
    private int experience;
    private BigDecimal servicePrice;
    private String description;
    private boolean available;
    private int serviceDurationMinutes = 60;

    public ServiceProvider() {
        super(UserRole.PROVIDER);
    }

    @Override
    public String getDashboardTitle() {
        return "Provider Dashboard";
    }

    @Override
    public String getWelcomeMessage() {
        if (categoryName == null || categoryName.isBlank()) {
            return getName();
        }
        return getName() + "  |  " + categoryName;
    }

    public int getProviderId() {
        return providerId;
    }

    public void setProviderId(int providerId) {
        this.providerId = providerId;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public int getExperience() {
        return experience;
    }

    public void setExperience(int experience) {
        this.experience = experience;
    }

    public BigDecimal getServicePrice() {
        return servicePrice;
    }

    public void setServicePrice(BigDecimal servicePrice) {
        this.servicePrice = servicePrice;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public int getServiceDurationMinutes() {
        return serviceDurationMinutes;
    }

    public void setServiceDurationMinutes(int serviceDurationMinutes) {
        this.serviceDurationMinutes = serviceDurationMinutes;
    }

    @Override
    public String toString() {
        return getName() + " - " + (categoryName == null ? "Provider" : categoryName);
    }
}
