package pe.edu.uni.pixelopina.vista;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import pe.edu.uni.pixelopina.modelo.*;
import pe.edu.uni.pixelopina.seguridad.SesionUsuario;
import pe.edu.uni.pixelopina.servicio.AnalizadorSentimiento;
import pe.edu.uni.pixelopina.servicio.ResenaServicio;
import pe.edu.uni.pixelopina.servicio.Servicios;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/** Ficha de un juego: datos, distribución de notas, formulario de reseña y reseñas con comentarios. */
public class DetalleJuegoVista extends ScrollPane {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Navegador nav;
    private final int idJuego;
    private final ResenaServicio servicio = Servicios.get().resenas();
    private final VBox raiz = new VBox(20);

    public DetalleJuegoVista(Navegador nav, int idJuego) {
        this.nav = nav;
        this.idJuego = idJuego;
        setFitToWidth(true);
        getStyleClass().add("scroll-limpio");
        raiz.getStyleClass().add("vista");
        setContent(raiz);
        construir();
    }

    private void construir() {
        Optional<JuegoResumen> opt = Servicios.get().juegos().resumen(idJuego);
        if (opt.isEmpty()) {
            nav.irACatalogo();
            return;
        }
        JuegoResumen r = opt.get();
        Juego j = r.juego();
        List<Resena> resenas = servicio.deJuego(idJuego);

        Button volver = new Button("←  Volver al catálogo");
        volver.getStyleClass().add("flat");
        volver.setOnAction(e -> nav.irACatalogo());

        // Cabecera
        Label titulo = new Label(j.titulo());
        titulo.getStyleClass().add("titulo-juego");
        FlowPane chips = new FlowPane(6, 6);
        j.generos().forEach(g -> chips.getChildren().add(Componentes.chip(g.nombre())));
        chips.getChildren().add(Componentes.chip("Clasificación +" + j.clasificacion().edadMinima()));
        Label meta = new Label((j.desarrollador() == null ? "Desarrollador desconocido" : j.desarrollador())
                + (j.fechaLanzamiento() == null ? "" : "  ·  Lanzamiento: " + j.fechaLanzamiento().format(FECHA)));
        meta.getStyleClass().add("texto-tenue");
        Label desc = new Label(j.descripcion());
        desc.setWrapText(true);
        desc.getStyleClass().add("descripcion");
        VBox info = new VBox(10, titulo, meta, chips, desc);
        HBox.setHgrow(info, Priority.ALWAYS);

        HBox cabecera = new HBox(24, Componentes.portada(j, 300, 180), info, panelPuntaje(r, resenas));
        cabecera.getStyleClass().add("panel");

        raiz.getChildren().setAll(volver, cabecera, formulario(j), listaResenas(resenas));
    }

    private VBox panelPuntaje(JuegoResumen r, List<Resena> resenas) {
        Label prom = new Label(r.totalResenas() == 0 ? "—" : Componentes.formatoPromedio(r.promedio()));
        prom.getStyleClass().add("promedio-grande");
        Label total = new Label(r.totalResenas() + " reseñas");
        total.getStyleClass().add("texto-tenue");
        VBox barras = new VBox(4);
        for (int i = 5; i >= 1; i--) {
            final int n = i;
            long c = resenas.stream().filter(x -> x.calificacion() == n).count();
            ProgressBar b = new ProgressBar(resenas.isEmpty() ? 0 : c / (double) resenas.size());
            b.setPrefWidth(130);
            b.getStyleClass().add("barra-estrellas");
            Label et = new Label(n + "★");
            et.setMinWidth(26);
            Label cnt = new Label(String.valueOf(c));
            cnt.getStyleClass().add("texto-tenue");
            HBox fila = new HBox(6, et, b, cnt);
            fila.setAlignment(Pos.CENTER_LEFT);
            barras.getChildren().add(fila);
        }
        VBox box = new VBox(6, prom, Componentes.estrellas(r.promedio()), total, barras);
        box.setAlignment(Pos.TOP_CENTER);
        box.setMinWidth(210);
        return box;
    }

    private VBox formulario(Juego j) {
        Usuario u = SesionUsuario.actual();
        Label t = new Label("Tu reseña");
        t.getStyleClass().add("titulo-seccion");
        VBox box = new VBox(10, t);
        box.getStyleClass().add("panel");
        if (j.clasificacion().edadMinima() > u.edadMaximaPermitida()) {
            box.getChildren().add(new Label("Este juego tiene clasificación +" + j.clasificacion().edadMinima()
                    + " y no corresponde a tu rango de edad."));
            return box;
        }
        Optional<Resena> mia = servicio.miResena(j.id());
        SelectorEstrellas estrellas = new SelectorEstrellas();
        TextField txtTitulo = new TextField();
        txtTitulo.setPromptText("Título de tu reseña");
        TextArea txtTexto = new TextArea();
        txtTexto.setPromptText("¿Qué te pareció el juego? (mínimo 10 caracteres)");
        txtTexto.setWrapText(true);
        txtTexto.setPrefRowCount(4);
        Label sentimiento = Componentes.badgeSentimiento(Sentimiento.NEUTRO);
        Label aviso = new Label();
        aviso.getStyleClass().add("aviso");
        Label contador = new Label("0 / 2000");
        contador.getStyleClass().add("texto-tenue");

        Runnable analizar = () -> {
            AnalizadorSentimiento.Resultado res = servicio.analizar(txtTitulo.getText() + ". " + txtTexto.getText());
            Label nuevo = Componentes.badgeSentimiento(res.sentimiento());
            sentimiento.setText(nuevo.getText());
            sentimiento.getStyleClass().setAll(nuevo.getStyleClass());
            int e = estrellas.getValor();
            boolean incoherente = e > 0 && ((e >= 4 && res.sentimiento() == Sentimiento.NEGATIVO)
                    || (e <= 2 && res.sentimiento() == Sentimiento.POSITIVO));
            aviso.setText(incoherente ? "⚠ Tu texto parece no coincidir con las estrellas que elegiste." : "");
            contador.setText(txtTexto.getText().length() + " / 2000");
        };
        txtTexto.textProperty().addListener((o, a, n) -> analizar.run());
        txtTitulo.textProperty().addListener((o, a, n) -> analizar.run());
        estrellas.valorProperty().addListener((o, a, n) -> analizar.run());

        mia.ifPresent(r -> {
            estrellas.setValor(r.calificacion());
            txtTitulo.setText(r.titulo());
            txtTexto.setText(r.texto());
        });

        Button publicar = new Button(mia.isPresent() ? "Actualizar reseña" : "Publicar reseña");
        publicar.getStyleClass().add("accent");
        publicar.setDefaultButton(false);
        publicar.setOnAction(e -> Componentes.intentar(() -> {
            servicio.publicar(j, estrellas.getValor(), txtTitulo.getText(), txtTexto.getText());
            Componentes.toast(mia.isPresent() ? "Reseña actualizada" : "Reseña publicada");
            construir();
        }));
        HBox acciones = new HBox(10, publicar);
        mia.ifPresent(r -> {
            Button borrar = new Button("Eliminar");
            borrar.getStyleClass().add("danger");
            borrar.setOnAction(e -> {
                if (Componentes.confirmar("¿Eliminar tu reseña? También se borrarán sus comentarios.")) {
                    Componentes.intentar(() -> {
                        servicio.eliminar(r);
                        Componentes.toast("Reseña eliminada");
                        construir();
                    });
                }
            });
            acciones.getChildren().add(borrar);
        });
        HBox filaEstrellas = new HBox(14, new Label("Calificación:"), estrellas, Componentes.espaciador(),
                new Label("Sentimiento detectado:"), sentimiento);
        filaEstrellas.setAlignment(Pos.CENTER_LEFT);
        HBox pie = new HBox(10, acciones, aviso, Componentes.espaciador(), contador);
        pie.setAlignment(Pos.CENTER_LEFT);
        box.getChildren().addAll(filaEstrellas, txtTitulo, txtTexto, pie);
        analizar.run();
        return box;
    }

    private VBox listaResenas(List<Resena> resenas) {
        Label t = new Label("Reseñas de la comunidad (" + resenas.size() + ")");
        t.getStyleClass().add("titulo-seccion");
        VBox box = new VBox(12, t);
        if (resenas.isEmpty()) {
            Label v = new Label("Aún no hay reseñas. ¡Sé el primero en opinar!");
            v.getStyleClass().add("texto-tenue");
            box.getChildren().add(v);
        }
        resenas.forEach(r -> box.getChildren().add(tarjetaResena(r)));
        return box;
    }

    private VBox tarjetaResena(Resena r) {
        Usuario u = SesionUsuario.actual();
        Label avatar = new Label(r.nombreUsuario().substring(0, 1).toUpperCase());
        avatar.getStyleClass().add("avatar");
        Label autor = new Label(r.nombreUsuario());
        autor.getStyleClass().add("autor");
        Label fecha = new Label(r.fecha() == null ? "" : r.fecha().format(FECHA_HORA));
        fecha.getStyleClass().add("texto-tenue");
        HBox cab = new HBox(10, avatar, new VBox(0, autor, fecha), Componentes.espaciador(),
                Componentes.badgeSentimiento(r.sentimiento()), Componentes.estrellas(r.calificacion()));
        cab.setAlignment(Pos.CENTER_LEFT);
        Label tit = new Label(r.titulo());
        tit.getStyleClass().add("resena-titulo");
        Label txt = new Label(r.texto());
        txt.setWrapText(true);
        VBox card = new VBox(8, cab, tit, txt);
        card.getStyleClass().add("panel");
        if (r.esIncoherente()) {
            Label inc = new Label("⚠ La calificación no coincide con el tono del texto (detectado automáticamente)");
            inc.getStyleClass().add("aviso");
            card.getChildren().add(inc);
        }

        // Comentarios
        List<Comentario> comentarios = servicio.comentarios(r.id());
        VBox lista = new VBox(6);
        lista.setPadding(new Insets(4, 0, 0, 40));
        for (Comentario c : comentarios) {
            Label l = new Label(c.nombreUsuario() + ":  " + c.texto());
            l.setWrapText(true);
            HBox fila = new HBox(8, l, Componentes.espaciador());
            fila.setAlignment(Pos.CENTER_LEFT);
            if (c.idUsuario() == u.id() || u.esAdmin()) {
                Button x = new Button("✕");
                x.getStyleClass().addAll("flat", "small");
                x.setOnAction(e -> Componentes.intentar(() -> { servicio.eliminarComentario(c); construir(); }));
                fila.getChildren().add(x);
            }
            fila.getStyleClass().add("comentario");
            lista.getChildren().add(fila);
        }
        TextField nuevo = new TextField();
        nuevo.setPromptText("Escribe un comentario…");
        HBox.setHgrow(nuevo, Priority.ALWAYS);
        Button enviar = new Button("Comentar");
        enviar.setOnAction(e -> Componentes.intentar(() -> {
            servicio.comentar(r, nuevo.getText());
            Componentes.toast("Comentario publicado");
            construir();
        }));
        nuevo.setOnAction(e -> enviar.fire());
        HBox filaNuevo = new HBox(8, nuevo, enviar);
        lista.getChildren().add(filaNuevo);

        TitledPane tp = new TitledPane("Comentarios (" + comentarios.size() + ")", lista);
        tp.setExpanded(!comentarios.isEmpty() && comentarios.size() <= 2);
        tp.getStyleClass().add("comentarios");
        card.getChildren().add(tp);

        if (r.idUsuario() != u.id() && u.esAdmin()) {
            Button moderar = new Button("Eliminar (moderación)");
            moderar.getStyleClass().addAll("danger", "small");
            moderar.setOnAction(e -> {
                if (Componentes.confirmar("¿Eliminar la reseña de " + r.nombreUsuario() + "?")) {
                    Componentes.intentar(() -> { servicio.eliminar(r); construir(); });
                }
            });
            card.getChildren().add(moderar);
        }
        return card;
    }
}
