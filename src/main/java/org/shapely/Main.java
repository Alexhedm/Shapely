package org.shapely;

import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.shapely.utils.FirebaseAuthService;
import org.shapely.utils.LanguageManager;
import org.shapely.utils.UserSession;
import javafx.scene.image.Image;

import java.util.Objects;

public class Main extends Application {

    @Override
    public void start(Stage stage) throws Exception {

        var iconUrl = Objects.requireNonNull(
                Main.class.getResource("/images/Icon128.png"),
                "App icon not found"
        );
        stage.getIcons().add(new Image(iconUrl.toExternalForm()));

        ObjectNode session = UserSession.load();

        if (session != null && session.has("language")) {
            try {
                LanguageManager.setCurrentLang(
                        LanguageManager.Lang.valueOf(
                                session.get("language").asText()
                        )
                );
            } catch (IllegalArgumentException ignored) {
                LanguageManager.setCurrentLang(LanguageManager.Lang.EN);
            }
        }

        Parent root;

        if (session != null && session.has("uid") && session.has("idToken")) {
            FirebaseAuthService.restore(
                    session.get("uid").asText(),
                    session.get("idToken").asText()
            );

            root = FXMLLoader.load(
                    Objects.requireNonNull(getClass().getResource("/org/shapely/home.fxml"))
            );
        } else {
            root = FXMLLoader.load(
                    Objects.requireNonNull(getClass().getResource("/org/shapely/home.fxml"))
            );
        }

        Scene scene = new Scene(root);

        stage.setScene(scene);
        stage.setTitle("Shapely");

        stage.show();
    }
}
