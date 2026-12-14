package pe.edu.uni.pixelopina.servicio;

import pe.edu.uni.pixelopina.dao.CatalogoDAO;
import pe.edu.uni.pixelopina.dao.JuegoDAO;
import pe.edu.uni.pixelopina.dao.ResenaDAO;
import pe.edu.uni.pixelopina.modelo.*;

import java.util.*;
import java.util.stream.Collectors;

/** Catálogo de juegos: búsqueda, filtros, ranking y mantenimiento (admin). */
public class JuegoServicio {

    /** Reseñas mínimas que la fórmula bayesiana considera "confiables". */
    static final int MINIMO_CONFIABLE = 3;

    public enum Orden { MEJOR_VALORADOS, MAS_RESENADOS, MAS_RECIENTES, ALFABETICO }

    private final JuegoDAO juegoDAO;
    private final ResenaDAO resenaDAO;
    private final CatalogoDAO catalogoDAO;

    public JuegoServicio(JuegoDAO juegoDAO, ResenaDAO resenaDAO, CatalogoDAO catalogoDAO) {
        this.juegoDAO = juegoDAO;
        this.resenaDAO = resenaDAO;
        this.catalogoDAO = catalogoDAO;
    }

    public List<Genero> generos() { return catalogoDAO.listarGeneros(); }

    public List<ClasificacionEdad> clasificaciones() { return catalogoDAO.listarClasificaciones(); }

    /** Resumen de todos los juegos visibles para un usuario (respeta su rango de edad). */
    public List<JuegoResumen> resumenes(Usuario usuario) {
        List<Resena> todas = resenaDAO.listarTodas();
        return calcularResumenes(juegoDAO.listar(), todas).stream()
                .filter(r -> usuario == null || r.juego().clasificacion().edadMinima() <= usuario.edadMaximaPermitida())
                .toList();
    }

    public List<JuegoResumen> buscar(Usuario usuario, String texto, Genero genero, Orden orden) {
        String t = texto == null ? "" : AnalizadorSentimiento.normalizar(texto.strip());
        Comparator<JuegoResumen> cmp = switch (orden == null ? Orden.MEJOR_VALORADOS : orden) {
            case MEJOR_VALORADOS -> Comparator.comparingDouble(JuegoResumen::puntajePonderado).reversed();
            case MAS_RESENADOS -> Comparator.comparingInt(JuegoResumen::totalResenas).reversed();
            case MAS_RECIENTES -> Comparator.comparing((JuegoResumen r) -> r.juego().fechaLanzamiento(),
                    Comparator.nullsLast(Comparator.reverseOrder()));
            case ALFABETICO -> Comparator.comparing(r -> r.juego().titulo());
        };
        return resumenes(usuario).stream()
                .filter(r -> t.isEmpty()
                        || AnalizadorSentimiento.normalizar(r.juego().titulo()).contains(t)
                        || (r.juego().desarrollador() != null && AnalizadorSentimiento.normalizar(r.juego().desarrollador()).contains(t)))
                .filter(r -> genero == null || r.juego().tieneGenero(genero.id()))
                .sorted(cmp)
                .toList();
    }

    public Optional<JuegoResumen> resumen(int idJuego) {
        return juegoDAO.buscarPorId(idJuego)
                .map(j -> calcularResumenes(List.of(j), resenaDAO.listarPorJuego(idJuego)).get(0));
    }

    /**
     * Puntaje ponderado (fórmula bayesiana de IMDb):
     * WR = (v / (v + m)) * R + (m / (v + m)) * C
     * v = reseñas del juego, R = su promedio, m = mínimo confiable, C = promedio global.
     */
    public static List<JuegoResumen> calcularResumenes(List<Juego> juegos, List<Resena> resenas) {
        Map<Integer, IntSummaryStatistics> stats = resenas.stream()
                .collect(Collectors.groupingBy(Resena::idJuego, Collectors.summarizingInt(Resena::calificacion)));
        double c = resenas.stream().mapToInt(Resena::calificacion).average().orElse(3.0);
        int m = MINIMO_CONFIABLE;
        List<JuegoResumen> lista = new ArrayList<>();
        for (Juego j : juegos) {
            IntSummaryStatistics s = stats.get(j.id());
            int v = s == null ? 0 : (int) s.getCount();
            double r = s == null ? 0 : s.getAverage();
            double wr = v == 0 ? 0 : (v / (double) (v + m)) * r + (m / (double) (v + m)) * c;
            lista.add(new JuegoResumen(j, r, v, wr));
        }
        return lista;
    }

    public Juego guardar(Juego juego) {
        exigirAdmin();
        Validador.texto(juego.titulo(), "El título", 2, 100);
        if (juego.descripcion() != null && juego.descripcion().length() > 1000) {
            throw new ServicioException("La descripción no puede superar 1000 caracteres.");
        }
        if (juego.clasificacion() == null) throw new ServicioException("Elige la clasificación por edad.");
        if (juego.generos().isEmpty()) throw new ServicioException("Elige al menos un género.");
        if (juego.id() == 0) return juegoDAO.insertar(juego);
        juegoDAO.actualizar(juego);
        return juego;
    }

    public void eliminar(int idJuego) {
        exigirAdmin();
        juegoDAO.eliminar(idJuego);
    }

    static void exigirAdmin() {
        if (!pe.edu.uni.pixelopina.seguridad.SesionUsuario.actual().esAdmin()) {
            throw new ServicioException("Solo un administrador puede realizar esta acción.");
        }
    }
}
