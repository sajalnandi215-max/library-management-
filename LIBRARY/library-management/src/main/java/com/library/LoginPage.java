package com.library;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class LoginPage extends Application {

    @Override
    public void start(Stage primaryStage) {
        FirebaseConfig.initializeFirebase();

        VBox loginLayout = new VBox(15);
        loginLayout.setPadding(new Insets(20));

        Label label = new Label("Login as Admin or User");
        label.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password (Admin Only)");

        Button loginBtn = new Button("Login");

        loginBtn.setOnAction(e -> {
            String username = usernameField.getText().trim();
            String password = passwordField.getText().trim();

            LibraryController controller;
            Scene scene;

            if (username.equalsIgnoreCase("admin")) {

                if (password.equals("admin123")) {
                    // ✅ Admin login
                    controller = new LibraryController(true);
                    scene = new Scene(controller.getMainLayout(), 900, 600);
                    primaryStage.setTitle("Library Management System - Admin");

                } else {
                    // ❌ Wrong password
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setContentText("Wrong admin password!");
                    alert.show();
                    return;
                }

            } else {
                // ✅ Normal user
                controller = new LibraryController(false);
                scene = new Scene(controller.getMainLayout(), 900, 600);
                primaryStage.setTitle("Library Management System - User");
            }

            primaryStage.setScene(scene);
        });

        loginLayout.getChildren().addAll(label, usernameField, passwordField, loginBtn);

        Scene scene = new Scene(loginLayout, 400, 250);
        primaryStage.setScene(scene);
        primaryStage.setTitle("Library Login");
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}