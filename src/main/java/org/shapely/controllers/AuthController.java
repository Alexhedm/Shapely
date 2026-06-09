package org.shapely.controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.shapely.utils.FirebaseAuthService;

import java.util.Objects;

public class AuthController {

    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    @FXML
    private void handleLogin() {

        authenticate(false);
    }

    @FXML
    private void handleRegister() {

        authenticate(true);
    }

    private void authenticate(boolean register) {
        // Shared login/register logic
        try {
            FirebaseAuthService.login(
                    emailField.getText(),
                    passwordField.getText(),
                    register
            );


            Stage stage = (Stage) emailField.getScene().getWindow();
            stage.setScene(new Scene(
                    FXMLLoader.load(
                            Objects.requireNonNull(
                                    getClass().getResource("/org/shapely/home.fxml")
                            )
                    )
            ));

        } catch (Exception e) {

            errorLabel.setText(e.getMessage());
        }
    }
}
