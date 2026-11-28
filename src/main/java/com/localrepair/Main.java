package com.localrepair;

import com.localrepair.ui.AppNavigator;
import javafx.application.Application;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        AppNavigator.initialize(stage);
        AppNavigator.showLogin();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
