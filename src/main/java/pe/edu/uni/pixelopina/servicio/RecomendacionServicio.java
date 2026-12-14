package pe.edu.uni.pixelopina.servicio;

import pe.edu.uni.pixelopina.modelo.*;

import java.util.*;

/**
 * Motor de recomendación híbrido:
 * 1) Filtrado basado en contenido: perfil de gustos por género a partir de las notas del usuario
 *    (nota - 3, así un 5 suma +2 y un 1 resta -2).
 * 2) Popularidad: puntaje bayesiano del juego.
 * puntaje = 0.7 * afinidad normalizada + 0.3 * (puntaje ponderado / 5)
 */
public class RecomendacionServicio {

    public record Recomendacion(JuegoResumen resumen, double puntaje, String motivo) { }

    public List<Recomendacion> recomendar(List<JuegoResumen> catalogo, List<Resena> resenasUsuario, int limite) {
        Map<Integer, Juego> porId = new HashMap<>();
        catalogo.forEach(r -> porId.put(r.juego().id(), r.juego()));

        Map<Genero, Double> perfil = new HashMap<>();
        Set<Integer> yaResenados = new HashSet<>();
        for (Resena r : resenasUsuario) {
            yaResenados.add(r.idJuego());
            Juego j = porId.get(r.idJuego());
            if (j == null) continue;
            for (Genero g : j.generos()) perfil.merge(g, r.calificacion() - 3.0, Double::sum);
        }
        double maxAfinidad = perfil.values().stream().mapToDouble(Math::abs).max().orElse(1);

        List<Recomendacion> lista = new ArrayList<>();
        for (JuegoResumen jr : catalogo) {
            if (yaResenados.contains(jr.juego().id())) continue;
            double afinidad = 0;
            Genero mejor = null;
            for (Genero g : jr.juego().generos()) {
                double a = perfil.getOrDefault(g, 0.0);
                afinidad += a;
                if (a > 0 && (mejor == null || a > perfil.get(mejor))) mejor = g;
            }
            afinidad = jr.juego().generos().isEmpty() ? 0 : afinidad / jr.juego().generos().size() / maxAfinidad;
            double popularidad = jr.puntajePonderado() / 5.0;
            double puntaje = perfil.isEmpty() ? popularidad : 0.7 * afinidad + 0.3 * popularidad;
            String motivo = mejor != null
                    ? "Porque te gustan los juegos de " + mejor.nombre()
                    : jr.totalResenas() > 0 ? "Popular en la comunidad" : "Novedad en el catálogo";
            lista.add(new Recomendacion(jr, puntaje, motivo));
        }
        lista.sort(Comparator.comparingDouble(Recomendacion::puntaje).reversed());
        return lista.subList(0, Math.min(limite, lista.size()));
    }
}
