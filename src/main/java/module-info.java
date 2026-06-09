module org.shapely {
    requires javafx.controls;
    requires javafx.fxml;
    requires com.google.auth.oauth2;
    requires google.cloud.firestore;
    requires firebase.admin;
    requires java.desktop;
    requires com.google.gson;
    requires com.fasterxml.jackson.databind;
    requires annotations;

    // JavaFX FXML access
    opens org.shapely to javafx.fxml;
    opens org.shapely.controllers to javafx.fxml;
    opens org.shapely.utils to javafx.fxml;

    // Gson needs reflective access to DB models
    opens org.shapely.db to com.google.gson;

    // Public API exports
    exports org.shapely;
    exports org.shapely.controllers;
    exports org.shapely.utils;
    exports org.shapely.db;
}
