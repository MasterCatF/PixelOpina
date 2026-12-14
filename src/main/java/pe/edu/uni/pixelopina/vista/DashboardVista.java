package pe.edu.uni.pixelopina.vista;

import javafx.geometry.Pos;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import pe.edu.uni.pixelopina.PixelOpinaApp;
import pe.edu.uni.pixelopina.modelo.*;
import pe.edu.uni.pixelopina.seguridad.SesionUsuario;
import pe.edu.uni.pixelopina.servicio.EstadisticaServicio;
import pe.edu.uni.pixelopina.servicio.Servicios;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Panel de estadísticas con indicadores, gráficos y exportación a PDF/CSV. */
public class DashboardVista extends ScrollPane {

    public DashboardVista() {
        setFitToWidth(true);
        getStyleClass().add("scroll-limpio");
        Servicios s = Servicios.get();
        EstadisticaServicio est = s.estadisticas();
        List<JuegoResumen> juegos = s.juegos().resumenes(null);
        List<Resena> resenas = s.resenas().todas();
        int usuarios = SesionUsuario.actual().esAdmin() ? s.admin().usuarios().size()
                : (int) resenas.stream().map(Resena::idUsuario).distinct().count();
        EstadisticaServicio.Indicadores ind = est.indicadores(juegos, resenas, usuarios,
                s.resenas().todosLosComentarios().size());

        HBox kpis = new HBox(14,
                kpi("Juegos", String.valueOf(ind.juegos()), "en el catálogo"),
                kpi("Reseñas", String.valueOf(ind.resenas()), ind.comentarios() + " comentarios"),
                kpi(SesionUsuario.actual().esAdmin() ? "Usuarios" : "Autores", String.valueOf(ind.usuarios()), "registrados"),
                kpi("Promedio global", String.format(Locale.US, "%.2f ★", ind.promedioGlobal()), "de 5 estrellas"),
                kpi("Positivas", String.format(Locale.US, "%.0f%%", ind.porcentajePositivas()),
                        "Incoherentes detectadas: " + ind.incoherentes()));
        kpis.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));

        // Distribución de estrellas
        BarChart<String, Number> barras = new BarChart<>(new CategoryAxis(), new NumberAxis());
        barras.setTitle("Distribución de calificaciones");
        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        est.distribucionEstrellas(resenas).forEach((k, v) -> serie.getData().add(new XYChart.Data<>(k + " ★", v)));
        barras.getData().add(serie);
        barras.setLegendVisible(false);

        // Sentimiento
        PieChart pie = new PieChart();
        pie.setTitle("Sentimiento de las reseñas");
        est.distribucionSentimiento(resenas).forEach((k, v) -> {
            if (v > 0) pie.getData().add(new PieChart.Data(k.getEtiqueta() + " (" + v + ")", v));
        });

        // Promedio por género
        BarChart<Number, String> generos = new BarChart<>(new NumberAxis(0, 5, 1), new CategoryAxis());
        generos.setTitle("Promedio por género");
        XYChart.Series<Number, String> sg = new XYChart.Series<>();
        List<Juego> lista = juegos.stream().map(JuegoResumen::juego).toList();
        est.promedioPorGenero(lista, resenas).forEach((k, v) -> sg.getData().add(new XYChart.Data<>(v, k)));
        generos.getData().add(sg);
        generos.setLegendVisible(false);

        // Actividad mensual
        LineChart<String, Number> linea = new LineChart<>(new CategoryAxis(), new NumberAxis());
        linea.setTitle("Reseñas por mes");
        XYChart.Series<String, Number> sl = new XYChart.Series<>();
        Map<String, Long> act = est.actividadMensual(resenas);
        act.forEach((k, v) -> sl.getData().add(new XYChart.Data<>(k, v)));
        linea.getData().add(sl);
        linea.setLegendVisible(false);

        GridPane graficos = new GridPane(16, 16);
        graficos.add(envolver(barras), 0, 0);
        graficos.add(envolver(pie), 1, 0);
        graficos.add(envolver(generos), 0, 1);
        graficos.add(envolver(linea), 1, 1);
        ColumnConstraints cc = new ColumnConstraints();
        cc.setPercentWidth(50);
        graficos.getColumnConstraints().addAll(cc, cc);

        // Top 5
        VBox top = new VBox(6);
        Label tt = new Label("Top 5 (puntaje bayesiano)");
        tt.getStyleClass().add("titulo-seccion");
        top.getChildren().add(tt);
        List<JuegoResumen> ranking = s.juegos().buscar(null, "", null, null);
        int i = 1;
        for (JuegoResumen r : ranking.subList(0, Math.min(5, ranking.size()))) {
            Label pos = new Label(i++ + ".");
            pos.getStyleClass().add("rank");
            Label nom = new Label(r.juego().titulo());
            Label pts = new Label(String.format(Locale.US, "%.2f  (%d reseñas)", r.puntajePonderado(), r.totalResenas()));
            pts.getStyleClass().add("texto-tenue");
            HBox fila = new HBox(10, pos, nom, Componentes.espaciador(), Componentes.estrellas(r.promedio()), pts);
            fila.setAlignment(Pos.CENTER_LEFT);
            top.getChildren().add(fila);
        }
        top.getStyleClass().add("panel");

        Button pdf = new Button("Exportar ranking PDF");
        pdf.getStyleClass().add("accent");
        pdf.setOnAction(e -> exportar("ranking_pixelopina.pdf", "PDF", "*.pdf", f ->
                s.reportes().exportarRankingPdf(f.toPath(), ranking, ind)));
        Button csv = new Button("Exportar reseñas CSV");
        csv.setOnAction(e -> exportar("resenas_pixelopina.csv", "CSV (Excel)", "*.csv", f ->
                s.reportes().exportarResenasCsv(f.toPath(), resenas)));
        HBox cab = new HBox(10, Componentes.encabezado("Estadísticas", "Indicadores de la comunidad en tiempo real"),
                Componentes.espaciador(), csv, pdf);
        cab.setAlignment(Pos.CENTER_LEFT);

        VBox raiz = new VBox(18, cab, kpis, graficos, top);
        raiz.getStyleClass().add("vista");
        setContent(raiz);
    }

    private interface Exportador { void exportar(File f) throws Exception; }

    private static void exportar(String nombre, String desc, String ext, Exportador ex) {
        FileChooser fc = new FileChooser();
        fc.setInitialFileName(nombre);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(desc, ext));
        File f = fc.showSaveDialog(PixelOpinaApp.getEscenario());
        if (f == null) return;
        try {
            ex.exportar(f);
            Componentes.toast("Archivo guardado: " + f.getName());
        } catch (Exception e) {
            Componentes.error("No se pudo exportar: " + e.getMessage());
        }
    }

    private static VBox kpi(String titulo, String valor, String detalle) {
        Label t = new Label(titulo);
        t.getStyleClass().add("kpi-titulo");
        Label v = new Label(valor);
        v.getStyleClass().add("kpi-valor");
        Label d = new Label(detalle);
        d.getStyleClass().add("texto-tenue");
        VBox box = new VBox(4, t, v, d);
        box.getStyleClass().addAll("panel", "kpi");
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    private static StackPane envolver(Chart c) {
        c.setPrefHeight(300);
        c.setAnimated(true);
        StackPane p = new StackPane(c);
        p.getStyleClass().add("panel");
        return p;
    }
}
