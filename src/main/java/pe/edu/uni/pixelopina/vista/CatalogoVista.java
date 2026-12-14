package pe.edu.uni.pixelopina.vista;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import pe.edu.uni.pixelopina.modelo.Genero;
import pe.edu.uni.pixelopina.modelo.JuegoResumen;
import pe.edu.uni.pixelopina.seguridad.SesionUsuario;
import pe.edu.uni.pixelopina.servicio.JuegoServicio;
import pe.edu.uni.pixelopina.servicio.Servicios;

import java.util.ArrayList;
import java.util.List;

/** Catálogo de juegos con búsqueda en vivo, filtro por género y orden. */
public class CatalogoVista extends VBox {

    private final Navegador nav;
    private final TextField txtBuscar = new TextField();
    private final ComboBox<Genero> cboGenero = new ComboBox<>();
    private final ComboBox<String> cboOrden = new ComboBox<>();
    private final FlowPane grilla = new FlowPane(18, 18);
    private final Label lblConteo = new Label();

    public CatalogoVista(Navegador nav) {
        super(16);
        this.nav = nav;
        getStyleClass().add("vista");

        txtBuscar.setPromptText("Buscar por título o desarrollador…");
        txtBuscar.setPrefWidth(320);
        List<Genero> generos = new ArrayList<>();
        generos.add(null);
        generos.addAll(Servicios.get().juegos().generos());
        cboGenero.setItems(FXCollections.observableArrayList(generos));
        cboGenero.setPromptText("Todos los géneros");
        cboGenero.setButtonCell(celdaGenero());
        cboGenero.setCellFactory(l -> celdaGenero());
        cboOrden.setItems(FXCollections.observableArrayList("Mejor valorados", "Más reseñados", "Más recientes", "A - Z"));
        cboOrden.getSelectionModel().selectFirst();

        txtBuscar.textProperty().addListener((o, a, n) -> refrescar());
        cboGenero.valueProperty().addListener((o, a, n) -> refrescar());
        cboOrden.valueProperty().addListener((o, a, n) -> refrescar());

        HBox filtros = new HBox(12, txtBuscar, cboGenero, cboOrden, Componentes.espaciador(), lblConteo);
        filtros.setAlignment(Pos.CENTER_LEFT);
        lblConteo.getStyleClass().add("texto-tenue");

        grilla.setPadding(new Insets(4, 4, 20, 4));
        ScrollPane scroll = new ScrollPane(grilla);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("scroll-limpio");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        scroll.viewportBoundsProperty().addListener((o, a, b) -> grilla.setPrefWrapLength(b.getWidth() - 10));

        getChildren().addAll(Componentes.encabezado("Catálogo",
                "Descubre juegos y lee lo que opina la comunidad"), filtros, scroll);
        refrescar();
    }

    private static ListCell<Genero> celdaGenero() {
        return new ListCell<>() {
            @Override protected void updateItem(Genero g, boolean vacio) {
                super.updateItem(g, vacio);
                setText(vacio ? null : g == null ? "Todos los géneros" : g.nombre());
            }
        };
    }

    private void refrescar() {
        JuegoServicio.Orden orden = switch (cboOrden.getSelectionModel().getSelectedIndex()) {
            case 1 -> JuegoServicio.Orden.MAS_RESENADOS;
            case 2 -> JuegoServicio.Orden.MAS_RECIENTES;
            case 3 -> JuegoServicio.Orden.ALFABETICO;
            default -> JuegoServicio.Orden.MEJOR_VALORADOS;
        };
        List<JuegoResumen> lista = Servicios.get().juegos()
                .buscar(SesionUsuario.actual(), txtBuscar.getText(), cboGenero.getValue(), orden);
        grilla.getChildren().setAll(lista.stream().map(this::tarjeta).toList());
        lblConteo.setText(lista.size() + (lista.size() == 1 ? " juego" : " juegos"));
        if (lista.isEmpty()) {
            Label vacio = new Label("No se encontraron juegos con esos filtros.");
            vacio.getStyleClass().add("texto-tenue");
            grilla.getChildren().add(vacio);
        }
    }

    private VBox tarjeta(JuegoResumen r) {
        Label titulo = new Label(r.juego().titulo());
        titulo.getStyleClass().add("tarjeta-titulo");
        Label generos = new Label(r.juego().generosTexto());
        generos.getStyleClass().add("texto-tenue");
        Label prom = new Label(r.totalResenas() == 0 ? "Sin reseñas" : Componentes.formatoPromedio(r.promedio()));
        prom.getStyleClass().add("tarjeta-promedio");
        Label total = new Label(r.totalResenas() + " reseñas");
        total.getStyleClass().add("texto-tenue");
        HBox pie = new HBox(8, Componentes.estrellas(r.promedio()), prom, Componentes.espaciador(), total);
        pie.setAlignment(Pos.CENTER_LEFT);
        VBox card = new VBox(8, Componentes.portada(r.juego(), 232, 130), titulo, generos, pie);
        card.getStyleClass().add("tarjeta");
        card.setPrefWidth(256);
        card.setOnMouseClicked(e -> nav.abrirJuego(r.juego().id()));
        Tooltip.install(card, new Tooltip(r.juego().descripcion()));
        return card;
    }
}
