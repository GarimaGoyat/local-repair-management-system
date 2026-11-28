package com.localrepair.service;

import com.localrepair.config.DatabaseConnection;
import com.localrepair.dao.UserDAO;
import com.localrepair.exception.AuthenticationException;
import com.localrepair.exception.ValidationException;
import com.localrepair.model.Customer;
import com.localrepair.model.ServiceProvider;
import com.localrepair.model.User;
import com.localrepair.model.UserRole;
import com.localrepair.util.DatabaseErrors;
import com.localrepair.util.LoggerUtil;
import com.localrepair.util.PasswordUtil;
import com.localrepair.util.ValidationUtil;

import java.sql.Connection;
import java.sql.SQLException;

public class AuthService {

    private final UserDAO userDAO = new UserDAO();

    public Customer registerCustomer(String name, String email, String password, String confirmPassword,
                                     String phone, String address) {
        String cleanName = ValidationUtil.requireName(name);
        String cleanEmail = ValidationUtil.requireEmail(email);
        String cleanPassword = ValidationUtil.requirePassword(password);
        if (!cleanPassword.equals(confirmPassword)) {
            throw new ValidationException("Password and confirm password do not match.");
        }
        String cleanPhone = ValidationUtil.requirePhone(phone);
        String cleanAddress = ValidationUtil.requireAddress(address);
        try {
            if (userDAO.emailExists(cleanEmail)) {
                throw new ValidationException("An account with this email already exists.");
            }
            Customer customer = new Customer();
            customer.setName(cleanName);
            customer.setEmail(cleanEmail);
            customer.setPasswordHash(PasswordUtil.hash(cleanPassword));
            customer.setPhone(cleanPhone);
            customer.setAddress(cleanAddress);
            customer.setId(userDAO.insert(customer));
            LoggerUtil.info("Customer registered: " + cleanEmail);
            return customer;
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not create the account.", ex);
        }
    }

    public User login(String email, String password) {
        String cleanEmail;
        try {
            cleanEmail = ValidationUtil.requireEmail(email);
        } catch (ValidationException ex) {
            throw new AuthenticationException("Invalid email or password.");
        }
        if (password == null || password.isBlank()) {
            throw new AuthenticationException("Invalid email or password.");
        }
        try {
            User user = userDAO.findByEmail(cleanEmail)
                    .orElseThrow(() -> new AuthenticationException("Invalid email or password."));
            if (!PasswordUtil.verify(password, user.getPasswordHash())) {
                LoggerUtil.info("Failed login for " + cleanEmail);
                throw new AuthenticationException("Invalid email or password.");
            }
            if (user instanceof ServiceProvider provider && provider.getProviderId() <= 0) {
                throw new AuthenticationException("This provider account is incomplete. Ask the administrator to update it.");
            }
            LoggerUtil.info("Login succeeded for " + cleanEmail + " as " + user.getRole());
            return user;
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not sign in.", ex);
        }
    }

    public Customer updateCustomerProfile(Customer customer, String name, String phone, String address, String newPassword) {
        String cleanName = ValidationUtil.requireName(name);
        String cleanPhone = ValidationUtil.requirePhone(phone);
        String cleanAddress = ValidationUtil.requireAddress(address);
        String password = newPassword == null ? "" : newPassword;
        if (!password.isBlank()) {
            password = ValidationUtil.requirePassword(password);
        }
        customer.setName(cleanName);
        customer.setPhone(cleanPhone);
        customer.setAddress(cleanAddress);
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                userDAO.updateProfile(connection, customer);
                if (!password.isBlank()) {
                    userDAO.updatePassword(connection, customer.getId(), PasswordUtil.hash(password));
                }
                connection.commit();
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not update your profile.", ex);
        }
        try {
            User reloaded = userDAO.findById(customer.getId())
                    .orElseThrow(() -> new ValidationException("Profile was saved but could not be reloaded."));
            if (reloaded instanceof Customer updated) {
                LoggerUtil.info("Customer profile updated: " + updated.getEmail());
                return updated;
            }
            throw new ValidationException("The signed-in account is no longer a customer.");
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Profile was saved but could not be reloaded.", ex);
        }
    }

    public int countCustomers() {
        try {
            return userDAO.countByRole(UserRole.CUSTOMER);
        } catch (SQLException ex) {
            throw DatabaseErrors.from("Could not count customers.", ex);
        }
    }
}
