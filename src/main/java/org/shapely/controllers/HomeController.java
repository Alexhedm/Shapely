package org.shapely.controllers;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;
import org.shapely.utils.LanguageManager;
import org.shapely.utils.Strings;
import org.shapely.utils.UserSession;

import java.io.IOException;
import java.net.URL;
import java.util.Objects;
import java.util.ResourceBundle;

public class HomeController implements Initializable {

    @FXML private Button freeDrawButton;
    @FXML private Button dailyButton;
    @FXML private Button coopButton;
    @FXML private Button galleryButton;

    @FXML private ImageView languageImageView;
    @FXML private ImageView settingsImageView;
    @FXML private Button settingsButton;

    @FXML private javafx.scene.control.Label titleLabel;

    private final ContextMenu settingsMenu = new ContextMenu(); // Settings dropdown

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // Initialize home UI state
        updateText();
        updateLanguageIcon();
        setupSettingsMenu();
        updateSettingsIcon();
    }

    private void updateText() {
        // Update UI text based on language
        titleLabel.setText(Strings.get("title"));
        freeDrawButton.setText(Strings.get("freeDraw"));
        dailyButton.setText(Strings.get("daily"));
        coopButton.setText(Strings.get("coop"));
        galleryButton.setText(Strings.get("gallery"));
    }

    @FXML
    private void handleToggleLanguage() {
        // Switch app language
        if (LanguageManager.getCurrentLang() == LanguageManager.Lang.EN) {
            LanguageManager.setCurrentLang(LanguageManager.Lang.ES);
        } else {
            LanguageManager.setCurrentLang(LanguageManager.Lang.EN);
        }

        UserSession.saveLanguage(); // Persist language choice

        updateLanguageIcon();
        updateText();
        setupSettingsMenu();
    }

    private void updateSettingsIcon() {
        // Load settings icon image
        Image img = new Image(
                Objects.requireNonNull(
                        getClass().getResourceAsStream("/images/SettingsImg.png")
                )
        );
        settingsImageView.setImage(img);
    }

    private void updateLanguageIcon() {
        // Update flag/icon for current language
        String imgPath =
                LanguageManager.getCurrentLang() == LanguageManager.Lang.EN
                        ? "/images/LangImg1.png"
                        : "/images/LangImg2.png";

        Image img = new Image(Objects.requireNonNull(getClass().getResourceAsStream(imgPath)));
        languageImageView.setImage(img);
    }

    private void setupSettingsMenu() {
        // Build settings menu items
        settingsMenu.getItems().clear();

        MenuItem logout = new MenuItem(Strings.get("logout"));
        logout.setOnAction(_ -> handleLogout());

        settingsMenu.getItems().add(logout);
    }

    @FXML
    private void handleSettings() {
        // Show settings menu
        settingsMenu.show(
                settingsButton,
                javafx.geometry.Side.TOP,
                0, 0
        );
    }

    private void handleLogout() {
        // Clear session and return to login
        try {
            UserSession.clear();

            Parent root = FXMLLoader.load(
                    Objects.requireNonNull(getClass().getResource("/org/shapely/login.fxml"))
            );

            Stage stage = (Stage) settingsButton.getScene().getWindow();

            Scene oldScene = stage.getScene();
            Scene newScene = new Scene(
                    root,
                    oldScene.getWidth(),
                    oldScene.getHeight()
            );

            stage.setScene(newScene);
            stage.show();
            stage.setTitle("Shapely");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleFreeDraw(ActionEvent event) throws IOException {
        // Navigate to free draw mode
        loadScene(event, "/org/shapely/free_draw.fxml", Strings.get("freeDraw"));
    }

    @FXML
    private void handleDaily(ActionEvent event) throws IOException {
        // Navigate to daily challenge
        loadScene(event, "/org/shapely/Daily.fxml", Strings.get("daily"));
    }

    @FXML
    private void handleCoop() {
        // Placeholder for co-op mode
        System.out.println("Co-op not implemented");
    }

    @FXML
    private void handleGallery(ActionEvent event) throws IOException {
        // Navigate to gallery
        loadScene(event, "/org/shapely/gallery.fxml", Strings.get("galleryTitle"));
    }

    private void loadScene(ActionEvent event, String fxml, String title)
            throws IOException {

        // Shared scene loading logic
        Parent root = FXMLLoader.load(
                Objects.requireNonNull(getClass().getResource(fxml))
        );

        Stage stage = (Stage) ((Node) event.getSource())
                .getScene().getWindow();

        Scene oldScene = stage.getScene();
        Scene newScene = new Scene(
                root,
                oldScene.getWidth(),
                oldScene.getHeight()
        );

        boolean wasFullScreen = stage.isFullScreen();
        boolean wasMaximized = stage.isMaximized();

        stage.setScene(newScene);
        stage.setTitle(title);

        stage.setFullScreen(wasFullScreen);
        stage.setMaximized(wasMaximized);

        stage.show();
        stage.setTitle("Shapely");
    }
}
