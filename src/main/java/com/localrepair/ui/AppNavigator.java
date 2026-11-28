package com.localrepair.ui;

import com.localrepair.session.Session;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.io.IOException;

public final class AppNavigator {

    private static Stage stage;

    private AppNavigator() {
    }

    public static void initialize(Stage primaryStage) {
        stage = primaryStage;
        stage.setTitle("Local Repair and Service Management System");
        stage.setMinWidth(980);
        stage.setMinHeight(680);
    }

    public static void showLogin() {
        show("/fxml/login.fxml", "Sign in");
    }

    public static void showRegistration() {
        show("/fxml/register.fxml", "Create account");
    }

    public static void showDashboard() {
        show("/fxml/dashboard.fxml", "Dashboard");
    }

    public static void logout() {
        Session.clear();
        showLogin();
    }

    private static void show(String resource, String title) {
        if (stage == null) {
            throw new IllegalStateException("The JavaFX application has not been initialized.");
        }
        try {
            Parent root = FXMLLoader.load(AppNavigator.class.getResource(resource));
            Scene scene = new Scene(root);
            scene.getStylesheets().add(AppNavigator.class.getResource("/css/app.css").toExternalForm());
            stage.setScene(scene);
            stage.setTitle("Local Repair | " + title);
            stage.centerOnScreen();
            stage.show();
        } catch (IOException | RuntimeException ex) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Application error");
            alert.setHeaderText("Could not open the requested screen.");
            alert.setContentText(ex.getMessage() == null ? ex.toString() : ex.getMessage());
            alert.showAndWait();
        }
    }
}
