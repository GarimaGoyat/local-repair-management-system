package com.localrepair.ui;

import com.localrepair.model.User;
import com.localrepair.service.AuthService;
import com.localrepair.session.Session;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController {

    private final AuthService authService = new AuthService();

    @FXML
    private TextField emailField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Label messageLabel;

    @FXML
    private void login() {
        messageLabel.setText("");
        try {
            User user = authService.login(emailField.getText(), passwordField.getText());
            Session.setCurrentUser(user);
            AppNavigator.showDashboard();
        } catch (RuntimeException ex) {
            messageLabel.setText(ex.getMessage());
        }
    }

    @FXML
    private void openRegistration() {
        AppNavigator.showRegistration();
    }
}
