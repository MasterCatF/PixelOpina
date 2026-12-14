package pe.edu.uni.pixelopina;

import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import pe.edu.uni.pixelopina.vista.Componentes;

import java.io.IOException;
import java.util.Objects;

/** Aplicación JavaFX: administra el Stage y la navegación entre pantallas (FXML). */
public class PixelOpinaApp extends Application {

    private static Stage escenario;
    private static boolean temaOscuro = true;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) throws IOException {
        escenario = stage;
        Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
        stage.setTitle("PixelOpina · Reseñas de videojuegos");
        stage.getIcons().add(Componentes.iconoApp());
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        Scene scene = new Scene(cargar("login.fxml"), 1280, 800);
        scene.getStylesheets().add(css());
        stage.setScene(scene);
        stage.show();
    }

    static String css() {
        return Objects.requireNonNull(PixelOpinaApp.class.getResource("css/pixelopina.css")).toExternalForm();
    }

    private static Parent cargar(String fxml) throws IOException {
        return FXMLLoader.load(Objects.requireNonNull(PixelOpinaApp.class.getResource("fxml/" + fxml)));
    }

    public static void navegarA(String fxml) {
        try {
            escenario.getScene().setRoot(cargar(fxml));
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo cargar " + fxml, e);
        }
    }

    public static void alternarTema() {
        temaOscuro = !temaOscuro;
        Application.setUserAgentStylesheet(temaOscuro
                ? new PrimerDark().getUserAgentStylesheet()
                : new PrimerLight().getUserAgentStylesheet());
    }

    public static boolean isTemaOscuro() { return temaOscuro; }

    public static Stage getEscenario() { return escenario; }
}
