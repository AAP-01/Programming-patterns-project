package vanier.conference_management_system;

import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import vanier.conference_management_system.database.Database;

import java.io.IOException;

/** Starts the desktop app and loads its initial sign-in screen. */
public class Application extends javafx.application.Application {
    @Override
    public void start(Stage stage) throws IOException {
        Database.initialize();
        FXMLLoader fxmlLoader = new FXMLLoader(Application.class.getResource("log-in.fxml"), I18n.getBundle());
        Scene scene = new Scene(fxmlLoader.load(), 1920, 1080);
        stage.setTitle("ConCentral");
        stage.setScene(scene);

        // Configurations (optional)
        stage.setMaximized(true);   // Covers the whole screen while showing the task bar on top
        stage.setMinWidth(1280);
        stage.setMinHeight(720);

        stage.show();
    }
}
