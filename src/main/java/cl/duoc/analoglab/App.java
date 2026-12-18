package cl.duoc.analoglab;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class App extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource("view/main-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 1240, 850);
        scene.getStylesheets().add(
                App.class.getResource("view/app.css").toExternalForm());
        stage.setTitle("AnalogLab · Laboratorio fotográfico");
        stage.setMinWidth(980);
        stage.setMinHeight(720);
        stage.setScene(scene);
        stage.show();
    }
}
