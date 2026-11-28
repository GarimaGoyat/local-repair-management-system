package com.localrepair.service;

import com.localrepair.config.DatabaseConnection;
import com.localrepair.dao.BookingDAO;
import com.localrepair.dao.ProviderDAO;
import com.localrepair.dao.ServiceCategoryDAO;
import com.localrepair.dao.UserDAO;
import com.localrepair.exception.ValidationException;
import com.localrepair.model.AdminSummary;
import com.localrepair.model.BookingStatus;
import com.localrepair.model.ServiceCategory;
import com.localrepair.model.ServiceProvider;
import com.localrepair.model.User;
import com.localrepair.model.UserRole;
import com.localrepair.util.DatabaseErrors;
import com.localrepair.util.ValidationUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class AdminService {

    private final UserDAO userDAO = new UserDAO();
    private final ProviderDAO providerDAO = new ProviderDAO();
    private final BookingDAO bookingDAO = new BookingDAO();
    private final ServiceCategoryDAO categoryDAO = new ServiceCategoryDAO();
    private final AuthService authService = new AuthService();

    public List<User> findCustomers() {
        try {
            return userDAO.findByRole(UserRole.CUSTOMER);
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not load customers.", ex);
        }
    }

    public List<ServiceProvider> findProviders() {
        try {
            return providerDAO.findAll();
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not load service providers.", ex);
        }
    }

    public List<ServiceCategory> findCategories() {
        try {
            return categoryDAO.findAll();
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not load service categories.", ex);
        }
    }

    public AdminSummary getSummary() {
        try {
            Map<BookingStatus, Integer> counts = bookingDAO.countByStatus();
            return new AdminSummary(
                    userDAO.countByRole(UserRole.CUSTOMER),
                    providerDAO.countAll(),
                    bookingDAO.countAll(),
                    counts.getOrDefault(BookingStatus.PENDING, 0),
                    counts.getOrDefault(BookingStatus.ACCEPTED, 0),
                    counts.getOrDefault(BookingStatus.IN_PROGRESS, 0),
                    counts.getOrDefault(BookingStatus.COMPLETED, 0),
                    counts.getOrDefault(BookingStatus.REJECTED, 0),
                    counts.getOrDefault(BookingStatus.CANCELLED, 0),
                    bookingDAO.sumCompletedRevenue(),
                    bookingDAO.completedRevenueByCategory(),
                    bookingDAO.findRecent(10));
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not load dashboard statistics.", ex);
        }
    }

    public int addCategory(String name, String description) {
        ServiceCategory category = new ServiceCategory();
        category.setCategoryName(ValidationUtil.requireCategoryName(name));
        category.setDescription(ValidationUtil.optionalText(description, 1000, "Description"));
        try {
            if (categoryDAO.findByName(category.getCategoryName()).isPresent()) {
                throw new ValidationException("A service category with that name already exists.");
            }
            return categoryDAO.insert(category);
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not create the service category.", ex);
        }
    }

    public void updateCategory(int categoryId, String name, String description) {
        if (categoryId <= 0) {
            throw new ValidationException("Select a valid service category.");
        }
        ServiceCategory category = new ServiceCategory(categoryId, ValidationUtil.requireCategoryName(name),
                ValidationUtil.optionalText(description, 1000, "Description"));
        try {
            if (categoryDAO.findByName(category.getCategoryName())
                    .filter(existing -> existing.getId() != categoryId).isPresent()) {
                throw new ValidationException("A service category with that name already exists.");
            }
            categoryDAO.update(category);
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not update the service category.", ex);
        }
    }

    public void deleteCategory(int categoryId) {
        if (categoryId <= 0) {
            throw new ValidationException("Select a valid service category.");
        }
        try {
            if (providerDAO.countByCategory(categoryId) > 0 || bookingDAO.countByCategory(categoryId) > 0) {
                throw new ValidationException("This category is used by providers or booking history and cannot be deleted.");
            }
            categoryDAO.delete(categoryId);
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not delete the service category.", ex);
        }
    }

    public ServiceProvider addProvider(String name, String email, String password, String phone, String address,
                                       int categoryId, int experience, String price, String duration, String description) {
        return authService.registerProvider(name, email, password, password, phone, address,
                categoryId, String.valueOf(experience), price, duration, description);
    }

    public ServiceProvider updateProvider(ServiceProvider provider, String name, String email, String phone,
                                          String address, int categoryId, int experience, String price,
                                          String duration, String description, boolean available) {
        if (provider == null || provider.getProviderId() <= 0 || provider.getId() <= 0) {
            throw new ValidationException("Select a valid provider.");
        }
        provider.setName(ValidationUtil.requireName(name));
        provider.setEmail(ValidationUtil.requireEmail(email));
        provider.setPhone(ValidationUtil.requirePhone(phone));
        provider.setAddress(ValidationUtil.requireAddress(address));
        provider.setCategoryId(requireCategoryId(categoryId));
        provider.setExperience(requireExperience(experience));
        provider.setServicePrice(ValidationUtil.parsePrice(price));
        provider.setServiceDurationMinutes(ValidationUtil.parseServiceDuration(duration));
        provider.setDescription(ValidationUtil.optionalText(description, 1000, "Description"));
        provider.setAvailable(available);

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                if (userDAO.emailUsedBySomeoneElse(provider.getEmail(), provider.getId())) {
                    throw new ValidationException("An account with this email already exists.");
                }
                userDAO.updateAccount(connection, provider);
                providerDAO.update(connection, provider);
                connection.commit();
                return provider;
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not update the provider.", ex);
        }
    }

    public Map<String, BigDecimal> getRevenueByCategory() {
        try {
            return bookingDAO.completedRevenueByCategory();
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not load revenue reports.", ex);
        }
    }

    private int requireCategoryId(int categoryId) {
        if (categoryId <= 0) {
            throw new ValidationException("Select a valid service category.");
        }
        try {
            if (categoryDAO.findById(categoryId).isEmpty()) {
                throw new ValidationException("The selected service category no longer exists.");
            }
            return categoryId;
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not verify the service category.", ex);
        }
    }

    private int requireExperience(int experience) {
        if (experience < 0 || experience > 60) {
            throw new ValidationException("Experience must be between 0 and 60 years.");
        }
        return experience;
    }
}
