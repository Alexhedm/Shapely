package org.shapely.controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.layout.BorderPane;
import javafx.scene.Parent;
import javafx.scene.layout.Region;

import java.io.IOException;

public class FreeDrawController {

    @FXML private BorderPane rootPane;

    @FXML
    public void initialize() {
        // Load and embed drawing canvas
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/shapely/CanvasView.fxml"));
            Parent canvasView = loader.load();

            // Insert canvas into layout
            rootPane.setCenter(canvasView);

            // Center and size canvas
            BorderPane.setAlignment(canvasView, javafx.geometry.Pos.CENTER);
            ((Region) canvasView).setPrefSize(rootPane.getPrefWidth(), rootPane.getPrefHeight());
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
}
