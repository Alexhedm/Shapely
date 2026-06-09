package org.shapely.controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.shapely.utils.Strings;

import java.awt.Desktop;
import java.io.File;
import java.net.URL;
import java.util.Objects;
import java.util.ResourceBundle;

public class GalleryController implements Initializable {

    public Button backButton;
    @FXML
    private TilePane tilePane; // Holds gallery items

    private static final File GALLERY_DIR =
            new File(System.getProperty("user.home"), ".shapely/dailies"); // Saved drawings
    @FXML
    private Label galleryTitle;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Initialize gallery UI
        galleryTitle.setText(Strings.get("gallery"));
        backButton.setText(Strings.get("returnHome"));
        loadGallery();
    }

    private void loadGallery() {
        // Load saved images into gallery
        if (!GALLERY_DIR.exists()) return;

        File[] files = GALLERY_DIR.listFiles((e, name) ->
                name.toLowerCase().endsWith(".png"));

        if (files == null) return;

        for (File file : files) {
            tilePane.getChildren().add(createGalleryItem(file));
        }
    }

    private VBox createGalleryItem(File file) {
        // Create a single gallery tile
        Image image = new Image(file.toURI().toString(), 160, 160, true, true);

        ImageView imageView = new ImageView(image);
        imageView.setFitWidth(160);
        imageView.setFitHeight(160);
        imageView.setPreserveRatio(true);

        imageView.setOnMouseClicked(e -> openImage(file)); // Open image externally

        String name = file.getName().replace(".png", "");
        String[] parts = name.split("_", 2);

        String day = parts.length > 0 ? parts[0] : "Unknown day";
        String subject = parts.length > 1 ? parts[1] : "Unknown subject";

        Label dayLabel = new Label(day);
        dayLabel.setStyle("-fx-font-weight: bold;");

        Label subjectLabel = new Label(subject);

        VBox box = new VBox(6, imageView, dayLabel, subjectLabel);
        box.setPrefWidth(170);
        box.setAlignment(Pos.CENTER);

        return box;
    }

    private void openImage(File file) {
        // Open image in system viewer
        try {
            Desktop.getDesktop().open(file);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleBack() {
        // Return to home screen
        try {
            Parent root = FXMLLoader.load(
                    Objects.requireNonNull(getClass().getResource("/org/shapely/home.fxml"))
            );

            Stage stage = (Stage) tilePane.getScene().getWindow();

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
}
