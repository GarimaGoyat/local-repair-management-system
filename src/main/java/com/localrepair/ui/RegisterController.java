package com.localrepair.ui;

import com.localrepair.model.Customer;
import com.localrepair.model.ServiceCategory;
import com.localrepair.model.ServiceProvider;
import com.localrepair.model.User;
import com.localrepair.model.UserRole;
import com.localrepair.dao.ServiceCategoryDAO;
import com.localrepair.exception.ValidationException;
import com.localrepair.util.DatabaseErrors;
import com.localrepair.service.AuthService;
import com.localrepair.session.Session;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.util.List;

public class RegisterController {

    private final AuthService authService = new AuthService();
    private final ServiceCategoryDAO categoryDAO = new ServiceCategoryDAO();

    @FXML
    private TextField nameField;
    @FXML
    private TextField emailField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private TextField phoneField;
    @FXML
    private TextArea addressField;
    @FXML
    private ComboBox<UserRole> roleField;
    @FXML
    private VBox providerFields;
    @FXML
    private ComboBox<ServiceCategory> categoryField;
    @FXML
    private TextField experienceField;
    @FXML
    private TextField priceField;
    @FXML
    private TextField durationField;
    @FXML
    private TextArea descriptionField;
    @FXML
    private Label messageLabel;

    @FXML
    private void initialize() {
        roleField.setItems(FXCollections.observableArrayList(UserRole.CUSTOMER, UserRole.PROVIDER));
        roleField.setConverter(new StringConverter<>() {
            @Override
            public String toString(UserRole role) {
                return role == null ? "" : role.getDisplayName();
            }

            @Override
            public UserRole fromString(String value) {
                return "Service Provider".equals(value) ? UserRole.PROVIDER : UserRole.CUSTOMER;
            }
        });
        roleField.setValue(UserRole.CUSTOMER);
        roleField.setOnAction(event -> updateProviderFields());
        updateProviderFields();
        try {
            List<ServiceCategory> categories = categoryDAO.findAll();
            categoryField.setItems(FXCollections.observableArrayList(categories));
        } catch (SQLException ex) {
            messageLabel.setText(DatabaseErrors.from("Could not load service categories.", ex).getMessage());
        }
    }

    @FXML
    private void register() {
        messageLabel.setText("");
        try {
            User account;
            if (roleField.getValue() == UserRole.PROVIDER) {
                ServiceCategory selectedCategory = categoryField.getValue();
                if (selectedCategory == null) {
                    throw new ValidationException("Select a service category.");
                }
                ServiceProvider provider = authService.registerProvider(nameField.getText(), emailField.getText(),
                        passwordField.getText(), confirmPasswordField.getText(), phoneField.getText(),
                        addressField.getText(), selectedCategory.getId(), experienceField.getText(),
                        priceField.getText(), durationField.getText(), descriptionField.getText());
                account = provider;
            } else {
                Customer customer = authService.registerCustomer(nameField.getText(), emailField.getText(),
                        passwordField.getText(), confirmPasswordField.getText(), phoneField.getText(),
                        addressField.getText());
                account = customer;
            }
            Session.setCurrentUser(account);
            AppNavigator.showDashboard();
        } catch (RuntimeException ex) {
            messageLabel.setText(ex.getMessage());
        }
    }

    private void updateProviderFields() {
        boolean providerSelected = roleField.getValue() == UserRole.PROVIDER;
        providerFields.setVisible(providerSelected);
        providerFields.setManaged(providerSelected);
    }

    @FXML
    private void openLogin() {
        AppNavigator.showLogin();
    }
}
