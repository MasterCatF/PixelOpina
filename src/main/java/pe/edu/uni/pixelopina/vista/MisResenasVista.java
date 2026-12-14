package pe.edu.uni.pixelopina.vista;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import pe.edu.uni.pixelopina.modelo.Resena;
import pe.edu.uni.pixelopina.seguridad.SesionUsuario;
import pe.edu.uni.pixelopina.servicio.Servicios;

import java.time.format.DateTimeFormatter;

/** Historial de reseñas del usuario. */
public class MisResenasVista extends VBox {

    private final TableView<Resena> tabla = new TableView<>();

    public MisResenasVista(Navegador nav) {
        super(16);
        getStyleClass().add("vista");
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        tabla.getColumns().add(col("Juego", 200, r -> r.tituloJuego()));
        tabla.getColumns().add(col("Nota", 70, r -> r.calificacion() + " ★"));
        tabla.getColumns().add(col("Título", 220, Resena::titulo));
        tabla.getColumns().add(col("Sentimiento", 120, r -> r.sentimiento() == null ? "" : r.sentimiento().getEtiqueta()));
        tabla.getColumns().add(col("Fecha", 140, r -> r.fecha() == null ? "" : r.fecha().format(f)));
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.setPlaceholder(new Label("Todavía no escribiste reseñas. Ve al catálogo y elige un juego."));
        tabla.setRowFactory(tv -> {
            TableRow<Resena> fila = new TableRow<>();
            fila.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !fila.isEmpty()) nav.abrirJuego(fila.getItem().idJuego());
            });
            return fila;
        });
        VBox.setVgrow(tabla, Priority.ALWAYS);

        Button abrir = new Button("Abrir juego");
        abrir.setOnAction(e -> {
            Resena r = tabla.getSelectionModel().getSelectedItem();
            if (r != null) nav.abrirJuego(r.idJuego());
        });
        Button borrar = new Button("Eliminar reseña");
        borrar.getStyleClass().add("danger");
        borrar.setOnAction(e -> {
            Resena r = tabla.getSelectionModel().getSelectedItem();
            if (r != null && Componentes.confirmar("¿Eliminar tu reseña de " + r.tituloJuego() + "?")) {
                Componentes.intentar(() -> {
                    Servicios.get().resenas().eliminar(r);
                    Componentes.toast("Reseña eliminada");
                    cargar();
                });
            }
        });
        abrir.disableProperty().bind(tabla.getSelectionModel().selectedItemProperty().isNull());
        borrar.disableProperty().bind(tabla.getSelectionModel().selectedItemProperty().isNull());

        getChildren().addAll(Componentes.encabezado("Mis reseñas", "Doble clic en una fila para abrir el juego"),
                new HBox(10, abrir, borrar), tabla);
        cargar();
    }

    private void cargar() {
        tabla.setItems(FXCollections.observableArrayList(
                Servicios.get().resenas().deUsuario(SesionUsuario.actual().id())));
    }

    static <T> TableColumn<T, String> col(String titulo, double ancho, java.util.function.Function<T, String> valor) {
        TableColumn<T, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(ancho);
        c.setCellValueFactory(d -> new SimpleStringProperty(valor.apply(d.getValue())));
        return c;
    }

}
