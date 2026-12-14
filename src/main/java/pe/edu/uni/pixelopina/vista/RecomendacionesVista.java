package pe.edu.uni.pixelopina.vista;

import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import pe.edu.uni.pixelopina.modelo.Resena;
import pe.edu.uni.pixelopina.modelo.Usuario;
import pe.edu.uni.pixelopina.seguridad.SesionUsuario;
import pe.edu.uni.pixelopina.servicio.RecomendacionServicio.Recomendacion;
import pe.edu.uni.pixelopina.servicio.Servicios;

import java.util.List;

/** Recomendaciones personalizadas según los gustos del usuario. */
public class RecomendacionesVista extends VBox {

    public RecomendacionesVista(Navegador nav) {
        super(16);
        getStyleClass().add("vista");
        Usuario u = SesionUsuario.actual();
        Servicios s = Servicios.get();
        List<Resena> mias = s.resenas().deUsuario(u.id());
        List<Recomendacion> recs = s.recomendaciones().recomendar(s.juegos().resumenes(u), mias, 8);

        String sub = mias.isEmpty()
                ? "Aún no reseñas juegos: te mostramos los más valorados por la comunidad"
                : "Calculado a partir de tus " + mias.size() + " reseñas (afinidad por género + popularidad)";
        FlowPane grilla = new FlowPane(18, 18);
        int pos = 1;
        for (Recomendacion r : recs) {
            Label rank = new Label("#" + pos++);
            rank.getStyleClass().add("rank");
            Label titulo = new Label(r.resumen().juego().titulo());
            titulo.getStyleClass().add("tarjeta-titulo");
            Label motivo = new Label(r.motivo());
            motivo.getStyleClass().add("motivo");
            motivo.setWrapText(true);
            ProgressBar afinidad = new ProgressBar(Math.max(0.05, Math.min(1, r.puntaje())));
            afinidad.setMaxWidth(Double.MAX_VALUE);
            afinidad.getStyleClass().add("barra-afinidad");
            Label pct = new Label("Coincidencia " + Math.round(Math.max(0, Math.min(1, r.puntaje())) * 100) + "%");
            pct.getStyleClass().add("texto-tenue");
            HBox cab = new HBox(8, rank, Componentes.espaciador(), Componentes.estrellas(r.resumen().promedio()));
            cab.setAlignment(Pos.CENTER_LEFT);
            VBox card = new VBox(8, Componentes.portada(r.resumen().juego(), 232, 110), cab, titulo, motivo, afinidad, pct);
            card.getStyleClass().add("tarjeta");
            card.setPrefWidth(256);
            card.setOnMouseClicked(e -> nav.abrirJuego(r.resumen().juego().id()));
            grilla.getChildren().add(card);
        }
        if (recs.isEmpty()) grilla.getChildren().add(new Label("¡Ya reseñaste todo el catálogo!"));
        ScrollPane scroll = new ScrollPane(grilla);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("scroll-limpio");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        scroll.viewportBoundsProperty().addListener((o, a, b) -> grilla.setPrefWrapLength(b.getWidth() - 10));
        getChildren().addAll(Componentes.encabezado("Recomendados para ti", sub), scroll);
    }
}
