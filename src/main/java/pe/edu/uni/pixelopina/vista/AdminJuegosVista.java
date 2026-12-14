package pe.edu.uni.pixelopina.vista;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import pe.edu.uni.pixelopina.PixelOpinaApp;
import pe.edu.uni.pixelopina.modelo.*;
import pe.edu.uni.pixelopina.servicio.JuegoServicio;
import pe.edu.uni.pixelopina.servicio.Servicios;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static pe.edu.uni.pixelopina.vista.MisResenasVista.col;

/** Mantenimiento del catálogo (CRUD de juegos) para administradores. */
public class AdminJuegosVista extends VBox {

    private final TableView<JuegoResumen> tabla = new TableView<>();
    private final JuegoServicio servicio = Servicios.get().juegos();

    public AdminJuegosVista(Navegador nav) {
        super(16);
        getStyleClass().add("vista");
        tabla.getColumns().add(col("ID", 50, r -> String.valueOf(r.juego().id())));
        tabla.getColumns().add(col("Título", 200, r -> r.juego().titulo()));
        tabla.getColumns().add(col("Desarrollador", 150, r -> r.juego().desarrollador()));
        tabla.getColumns().add(col("Géneros", 170, r -> r.juego().generosTexto()));
        tabla.getColumns().add(col("Edad", 60, r -> "+" + r.juego().clasificacion().edadMinima()));
        tabla.getColumns().add(col("Promedio", 80, r -> String.format(Locale.US, "%.2f", r.promedio())));
        tabla.getColumns().add(col("Reseñas", 80, r -> String.valueOf(r.totalResenas())));
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(tabla, Priority.ALWAYS);

        Button nuevo = new Button("+ Nuevo juego");
        nuevo.getStyleClass().add("accent");
        nuevo.setOnAction(e -> editar(null));
        Button editar = new Button("Editar");
        editar.setOnAction(e -> editar(tabla.getSelectionModel().getSelectedItem().juego()));
        Button ver = new Button("Ver ficha");
        ver.setOnAction(e -> nav.abrirJuego(tabla.getSelectionModel().getSelectedItem().juego().id()));
        Button eliminar = new Button("Eliminar");
        eliminar.getStyleClass().add("danger");
        eliminar.setOnAction(e -> {
            JuegoResumen r = tabla.getSelectionModel().getSelectedItem();
            if (Componentes.confirmar("¿Eliminar \"" + r.juego().titulo() + "\"? Se borrarán también sus "
                    + r.totalResenas() + " reseñas (ON DELETE CASCADE).")) {
                Componentes.intentar(() -> {
                    servicio.eliminar(r.juego().id());
                    Componentes.toast("Juego eliminado");
                    cargar();
                });
            }
        });
        for (Button b : List.of(editar, ver, eliminar)) {
            b.disableProperty().bind(tabla.getSelectionModel().selectedItemProperty().isNull());
        }
        tabla.setRowFactory(tv -> {
            TableRow<JuegoResumen> fila = new TableRow<>();
            fila.setOnMouseClicked(e -> { if (e.getClickCount() == 2 && !fila.isEmpty()) editar(fila.getItem().juego()); });
            return fila;
        });
        getChildren().addAll(Componentes.encabezado("Gestión de juegos", "Registrar, editar y eliminar juegos del catálogo"),
                new HBox(10, nuevo, editar, ver, eliminar), tabla);
        cargar();
    }

    private void cargar() {
        tabla.setItems(FXCollections.observableArrayList(servicio.buscar(null, "", null, JuegoServicio.Orden.ALFABETICO)));
    }

    private void editar(Juego juego) {
        Dialog<Juego> d = new Dialog<>();
        d.initOwner(PixelOpinaApp.getEscenario());
        d.setTitle(juego == null ? "Nuevo juego" : "Editar juego");
        d.setHeaderText(juego == null ? "Registrar un juego en el catálogo" : juego.titulo());
        ButtonType guardar = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(guardar, ButtonType.CANCEL);

        TextField titulo = new TextField(juego == null ? "" : juego.titulo());
        TextField dev = new TextField(juego == null ? "" : juego.desarrollador());
        DatePicker fecha = new DatePicker(juego == null ? null : juego.fechaLanzamiento());
        ComboBox<ClasificacionEdad> clas = new ComboBox<>(FXCollections.observableArrayList(servicio.clasificaciones()));
        TextArea desc = new TextArea(juego == null ? "" : juego.descripcion());
        desc.setWrapText(true);
        desc.setPrefRowCount(4);
        FlowPane generos = new FlowPane(10, 8);
        generos.setPrefWrapLength(380);
        for (Genero g : servicio.generos()) {
            CheckBox cb = new CheckBox(g.nombre());
            cb.setUserData(g);
            cb.setSelected(juego != null && juego.tieneGenero(g.id()));
            generos.getChildren().add(cb);
        }
        if (juego != null) {
            clas.getItems().stream().filter(c -> c.id() == juego.clasificacion().id()).findFirst().ifPresent(clas::setValue);
        }

        GridPane g = new GridPane(10, 10);
        g.setPadding(new Insets(10));
        g.addRow(0, new Label("Título *"), titulo);
        g.addRow(1, new Label("Desarrollador"), dev);
        g.addRow(2, new Label("Lanzamiento"), fecha);
        g.addRow(3, new Label("Clasificación *"), clas);
        g.addRow(4, new Label("Géneros *"), generos);
        g.addRow(5, new Label("Descripción"), desc);
        d.getDialogPane().setContent(g);
        d.getDialogPane().setPrefWidth(560);

        // Validar antes de cerrar el diálogo
        Button btn = (Button) d.getDialogPane().lookupButton(guardar);
        btn.addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
            List<Genero> sel = generos.getChildren().stream().map(n -> (CheckBox) n).filter(CheckBox::isSelected)
                    .map(cb -> (Genero) cb.getUserData()).toList();
            Juego j = new Juego(juego == null ? 0 : juego.id(), titulo.getText().strip(), desc.getText().strip(),
                    dev.getText().strip(), fecha.getValue(), juego == null ? null : juego.portada(), clas.getValue(), sel);
            try {
                servicio.guardar(j);
                d.setResult(j);
            } catch (RuntimeException ex) {
                ev.consume();
                Componentes.error(ex.getMessage());
            }
        });
        Optional<Juego> r = d.showAndWait();
        if (r.isPresent()) {
            Componentes.toast(juego == null ? "Juego registrado" : "Juego actualizado");
            cargar();
        }
    }
}
