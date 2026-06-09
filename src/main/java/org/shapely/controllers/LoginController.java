package org.shapely.controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.shapely.utils.FirebaseAuthService;
import org.shapely.utils.UserSession;

import java.util.Objects;

public class LoginController {

    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private CheckBox rememberMeCheckBox;

    @FXML
    private void handleLogin() {
        // Login action
        authenticate(false);
    }

    @FXML
    private void handleRegister() {
        // Register action
        authenticate(true);
    }

    private void authenticate(boolean register) {
        // Shared login/register logic
        errorLabel.setText("");

        try {
            // Firebase authentication
            FirebaseAuthService.login(
                    emailField.getText(),
                    passwordField.getText(),
                    register
            );

            if (rememberMeCheckBox.isSelected()) {
                // Save session locally
                UserSession.save(
                        FirebaseAuthService.getUserId(),
                        FirebaseAuthService.getIdToken(),
                        emailField.getText()
                );
            }

            // Go to home screen
            loadHome();

        }
        catch (Exception e) {
            // Authentication error feedback
            errorLabel.setText("Authentication failed.");
            e.printStackTrace();
        }
    }

    private void loadHome() throws Exception {
        // Switch to home scene
        Parent root = FXMLLoader.load(
                Objects.requireNonNull(getClass().getResource("/org/shapely/home.fxml"))
        );

        Stage stage = (Stage) emailField.getScene().getWindow();

        Scene oldScene = stage.getScene();
        Scene newScene = new Scene(
                root,
                oldScene.getWidth(),
                oldScene.getHeight()
        );

        stage.setScene(newScene);
        stage.show();
    }
}
