package pe.edu.uni.pixelopina.servicio;

import pe.edu.uni.pixelopina.modelo.*;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

/** Indicadores para el panel de estadísticas (dashboard). */
public class EstadisticaServicio {

    public record Indicadores(int juegos, int resenas, int usuarios, int comentarios, double promedioGlobal,
                              double porcentajePositivas, int incoherentes) { }

    public Indicadores indicadores(List<JuegoResumen> juegos, List<Resena> resenas, int usuarios, int comentarios) {
        double prom = resenas.stream().mapToInt(Resena::calificacion).average().orElse(0);
        long positivas = resenas.stream().filter(r -> r.sentimiento() == Sentimiento.POSITIVO).count();
        int incoherentes = (int) resenas.stream().filter(Resena::esIncoherente).count();
        return new Indicadores(juegos.size(), resenas.size(), usuarios, comentarios, prom,
                resenas.isEmpty() ? 0 : positivas * 100.0 / resenas.size(), incoherentes);
    }

    /** Cantidad de reseñas por número de estrellas (1..5). */
    public Map<Integer, Long> distribucionEstrellas(List<Resena> resenas) {
        Map<Integer, Long> mapa = new TreeMap<>();
        for (int i = 1; i <= 5; i++) mapa.put(i, 0L);
        resenas.forEach(r -> mapa.merge(r.calificacion(), 1L, Long::sum));
        return mapa;
    }

    public Map<Sentimiento, Long> distribucionSentimiento(List<Resena> resenas) {
        Map<Sentimiento, Long> mapa = new EnumMap<>(Sentimiento.class);
        for (Sentimiento s : Sentimiento.values()) mapa.put(s, 0L);
        resenas.stream().filter(r -> r.sentimiento() != null).forEach(r -> mapa.merge(r.sentimiento(), 1L, Long::sum));
        return mapa;
    }

    /** Promedio de calificación por género. */
    public Map<String, Double> promedioPorGenero(List<Juego> juegos, List<Resena> resenas) {
        Map<Integer, Juego> porId = juegos.stream().collect(Collectors.toMap(Juego::id, j -> j));
        Map<String, DoubleSummaryStatistics> acc = new TreeMap<>();
        for (Resena r : resenas) {
            Juego j = porId.get(r.idJuego());
            if (j == null) continue;
            for (Genero g : j.generos()) {
                acc.computeIfAbsent(g.nombre(), k -> new DoubleSummaryStatistics()).accept(r.calificacion());
            }
        }
        Map<String, Double> res = new LinkedHashMap<>();
        acc.forEach((k, v) -> res.put(k, v.getAverage()));
        return res;
    }

    /** Reseñas por mes en los últimos 6 meses. */
    public Map<String, Long> actividadMensual(List<Resena> resenas) {
        Map<String, Long> mapa = new LinkedHashMap<>();
        LocalDate hoy = LocalDate.now();
        for (int i = 5; i >= 0; i--) {
            LocalDate mes = hoy.minusMonths(i);
            String clave = mes.getMonth().getDisplayName(TextStyle.SHORT, new Locale("es")) + " " + mes.getYear() % 100;
            long n = resenas.stream().filter(r -> r.fecha() != null
                    && r.fecha().getYear() == mes.getYear() && r.fecha().getMonth() == mes.getMonth()).count();
            mapa.put(clave, n);
        }
        return mapa;
    }
}
