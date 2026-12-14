package pe.edu.uni.pixelopina.vista;

import javafx.animation.*;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;
import pe.edu.uni.pixelopina.PixelOpinaApp;
import pe.edu.uni.pixelopina.modelo.Juego;
import pe.edu.uni.pixelopina.modelo.Sentimiento;

import java.util.Locale;

/** Componentes visuales reutilizables. */
public final class Componentes {

    private static final String[][] PALETAS = {
            {"#7c3aed", "#db2777"}, {"#2563eb", "#06b6d4"}, {"#059669", "#84cc16"}, {"#dc2626", "#f59e0b"},
            {"#4f46e5", "#0ea5e9"}, {"#9333ea", "#2563eb"}, {"#0f766e", "#22d3ee"}, {"#be123c", "#7c3aed"}};

    private Componentes() { }

    public static Image iconoApp() {
        Canvas c = new Canvas(64, 64);
        GraphicsContext g = c.getGraphicsContext2D();
        g.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#7c3aed")), new Stop(1, Color.web("#db2777"))));
        g.fillRoundRect(0, 0, 64, 64, 18, 18);
        g.setFill(Color.WHITE);
        g.setFont(Font.font("Segoe UI", FontWeight.BOLD, 40));
        g.fillText("P", 18, 47);
        javafx.scene.SnapshotParameters sp = new javafx.scene.SnapshotParameters();
        sp.setFill(Color.TRANSPARENT);
        return c.snapshot(sp, null);
    }

    /** Portada generada: degradado según el título + iniciales (no requiere imágenes externas). */
    public static StackPane portada(Juego j, double ancho, double alto) {
        String[] p = PALETAS[Math.floorMod(j.titulo().hashCode(), PALETAS.length)];
        StackPane caja = new StackPane();
        caja.setMinSize(ancho, alto);
        caja.setPrefSize(ancho, alto);
        caja.setMaxSize(ancho, alto);
        caja.setStyle("-fx-background-color: linear-gradient(to bottom right, " + p[0] + ", " + p[1] + ");"
                + "-fx-background-radius: 12;");
        Label ini = new Label(iniciales(j.titulo()));
        ini.setStyle("-fx-text-fill: rgba(255,255,255,0.92); -fx-font-weight: bold; -fx-font-size: " + (alto * 0.32) + "px;");
        Label edad = new Label("+" + j.clasificacion().edadMinima());
        edad.getStyleClass().add("badge-edad");
        StackPane.setAlignment(edad, Pos.TOP_RIGHT);
        StackPane.setMargin(edad, new javafx.geometry.Insets(8));
        caja.getChildren().addAll(ini, edad);
        return caja;
    }

    private static String iniciales(String titulo) {
        StringBuilder sb = new StringBuilder();
        for (String w : titulo.split("\\s+")) {
            if (w.length() > 2 && sb.length() < 2) sb.append(Character.toUpperCase(w.charAt(0)));
        }
        return sb.isEmpty() ? titulo.substring(0, 1).toUpperCase() : sb.toString();
    }

    public static Label estrellas(double promedio) {
        int llenas = (int) Math.round(promedio);
        Label l = new Label("★".repeat(llenas) + "☆".repeat(5 - llenas));
        l.getStyleClass().add("estrellas");
        return l;
    }

    public static String formatoPromedio(double v) {
        return String.format(Locale.US, "%.1f", v);
    }

    public static Label badgeSentimiento(Sentimiento s) {
        Label l = new Label(s == null ? "Sin analizar" : s.getIcono() + "  " + s.getEtiqueta());
        l.getStyleClass().addAll("badge", s == null ? "badge-neutro" : "badge-" + s.name().toLowerCase());
        return l;
    }

    public static Label chip(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("chip");
        return l;
    }

    public static VBox encabezado(String titulo, String subtitulo) {
        Label t = new Label(titulo);
        t.getStyleClass().add("titulo-vista");
        Label s = new Label(subtitulo);
        s.getStyleClass().add("subtitulo-vista");
        return new VBox(2, t, s);
    }

    public static Region espaciador() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    public static void animarEntrada(Node n) {
        n.setOpacity(0);
        n.setTranslateY(12);
        FadeTransition f = new FadeTransition(Duration.millis(260), n);
        f.setToValue(1);
        TranslateTransition t = new TranslateTransition(Duration.millis(260), n);
        t.setToY(0);
        new ParallelTransition(f, t).play();
    }

    /** Notificación flotante que desaparece sola. */
    public static void toast(String mensaje) {
        Window w = PixelOpinaApp.getEscenario();
        Label l = new Label("✔  " + mensaje);
        l.getStyleClass().add("toast");
        l.setStyle("-fx-background-color: #16a34a; -fx-text-fill: white; -fx-padding: 12 20; "
                + "-fx-background-radius: 10; -fx-font-size: 14px; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.35), 14, 0, 0, 4);");
        Popup p = new Popup();
        p.getContent().add(l);
        p.setAutoHide(true);
        p.show(w);
        p.setX(w.getX() + w.getWidth() - l.prefWidth(-1) - 60);
        p.setY(w.getY() + w.getHeight() - 110);
        FadeTransition f = new FadeTransition(Duration.millis(600), l);
        f.setDelay(Duration.seconds(2.2));
        f.setToValue(0);
        f.setOnFinished(e -> p.hide());
        f.play();
    }

    public static void error(String mensaje) {
        Alert a = new Alert(Alert.AlertType.WARNING, mensaje, ButtonType.OK);
        a.setHeaderText("No se pudo completar la acción");
        a.initOwner(PixelOpinaApp.getEscenario());
        a.showAndWait();
    }

    public static boolean confirmar(String mensaje) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, mensaje, ButtonType.YES, ButtonType.NO);
        a.setHeaderText("Confirmar");
        a.initOwner(PixelOpinaApp.getEscenario());
        return a.showAndWait().filter(b -> b == ButtonType.YES).isPresent();
    }

    /** Ejecuta una acción mostrando el mensaje de error de negocio si falla. */
    public static void intentar(Runnable accion) {
        try {
            accion.run();
        } catch (RuntimeException e) {
            error(e.getMessage() == null ? e.toString() : e.getMessage());
        }
    }
}
