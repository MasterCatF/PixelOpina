package pe.edu.uni.pixelopina.vista;

import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import pe.edu.uni.pixelopina.modelo.Comentario;
import pe.edu.uni.pixelopina.modelo.Resena;
import pe.edu.uni.pixelopina.modelo.Sentimiento;
import pe.edu.uni.pixelopina.servicio.ResenaServicio;
import pe.edu.uni.pixelopina.servicio.Servicios;

import java.time.format.DateTimeFormatter;

import static pe.edu.uni.pixelopina.vista.MisResenasVista.col;

/** Moderación de contenido asistida por el análisis de sentimiento. */
public class ModeracionVista extends VBox {

    private final ResenaServicio servicio = Servicios.get().resenas();
    private final TableView<Resena> tablaResenas = new TableView<>();
    private final TableView<Comentario> tablaComentarios = new TableView<>();
    private final ComboBox<String> filtro = new ComboBox<>(FXCollections.observableArrayList(
            "Todas", "Solo incoherentes", "Solo negativas"));

    public ModeracionVista(Navegador nav) {
        super(16);
        getStyleClass().add("vista");
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        tablaResenas.getColumns().add(col("Juego", 150, Resena::tituloJuego));
        tablaResenas.getColumns().add(col("Usuario", 110, Resena::nombreUsuario));
        tablaResenas.getColumns().add(col("Nota", 70, r -> r.calificacion() + " ★"));
        tablaResenas.getColumns().add(col("Texto", 320, r -> r.titulo() + " — " + r.texto()));
        tablaResenas.getColumns().add(col("Sentimiento", 100, r -> r.sentimiento() == null ? "" : r.sentimiento().getEtiqueta()));
        tablaResenas.getColumns().add(col("Alerta", 110, r -> r.esIncoherente() ? "⚠ Incoherente" : ""));
        tablaResenas.getColumns().add(col("Fecha", 120, r -> r.fecha() == null ? "" : r.fecha().format(f)));
        tablaResenas.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tablaResenas.setRowFactory(tv -> new TableRow<>() {
            @Override protected void updateItem(Resena r, boolean vacio) {
                super.updateItem(r, vacio);
                getStyleClass().remove("fila-alerta");
                if (!vacio && r != null && r.esIncoherente()) getStyleClass().add("fila-alerta");
            }
        });

        tablaComentarios.getColumns().add(col("Usuario", 120, Comentario::nombreUsuario));
        tablaComentarios.getColumns().add(col("Comentario", 500, Comentario::texto));
        tablaComentarios.getColumns().add(col("Fecha", 140, c -> c.fecha() == null ? "" : c.fecha().format(f)));
        tablaComentarios.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        filtro.getSelectionModel().selectFirst();
        filtro.valueProperty().addListener((o, a, n) -> cargar());

        Button verJuego = new Button("Ver juego");
        verJuego.setOnAction(e -> nav.abrirJuego(tablaResenas.getSelectionModel().getSelectedItem().idJuego()));
        Button borrarResena = new Button("Eliminar reseña");
        borrarResena.getStyleClass().add("danger");
        borrarResena.setOnAction(e -> {
            Resena r = tablaResenas.getSelectionModel().getSelectedItem();
            if (Componentes.confirmar("¿Eliminar la reseña de " + r.nombreUsuario() + " sobre " + r.tituloJuego() + "?")) {
                Componentes.intentar(() -> { servicio.eliminar(r); Componentes.toast("Reseña eliminada"); cargar(); });
            }
        });
        verJuego.disableProperty().bind(tablaResenas.getSelectionModel().selectedItemProperty().isNull());
        borrarResena.disableProperty().bind(tablaResenas.getSelectionModel().selectedItemProperty().isNull());
        Button borrarComentario = new Button("Eliminar comentario");
        borrarComentario.getStyleClass().add("danger");
        borrarComentario.disableProperty().bind(tablaComentarios.getSelectionModel().selectedItemProperty().isNull());
        borrarComentario.setOnAction(e -> {
            Comentario c = tablaComentarios.getSelectionModel().getSelectedItem();
            if (Componentes.confirmar("¿Eliminar el comentario de " + c.nombreUsuario() + "?")) {
                Componentes.intentar(() -> { servicio.eliminarComentario(c); Componentes.toast("Comentario eliminado"); cargar(); });
            }
        });

        HBox barra = new HBox(10, new Label("Filtrar:"), filtro, Componentes.espaciador(), verJuego, borrarResena);
        barra.setAlignment(Pos.CENTER_LEFT);
        TabPane tabs = new TabPane(
                new Tab("Reseñas", new VBox(10, barra, tablaResenas)),
                new Tab("Comentarios", new VBox(10, new HBox(10, borrarComentario), tablaComentarios)));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tablaResenas, Priority.ALWAYS);
        VBox.setVgrow(tablaComentarios, Priority.ALWAYS);
        VBox.setVgrow(tabs, Priority.ALWAYS);
        getChildren().addAll(Componentes.encabezado("Moderación",
                "Las filas resaltadas tienen una nota que contradice el texto (posible spam o error)"), tabs);
        cargar();
    }

    private void cargar() {
        FilteredList<Resena> lista = new FilteredList<>(FXCollections.observableArrayList(servicio.todas()));
        switch (filtro.getSelectionModel().getSelectedIndex()) {
            case 1 -> lista.setPredicate(Resena::esIncoherente);
            case 2 -> lista.setPredicate(r -> r.sentimiento() == Sentimiento.NEGATIVO);
            default -> lista.setPredicate(r -> true);
        }
        tablaResenas.setItems(lista);
        tablaComentarios.setItems(FXCollections.observableArrayList(servicio.todosLosComentarios()));
    }
}
