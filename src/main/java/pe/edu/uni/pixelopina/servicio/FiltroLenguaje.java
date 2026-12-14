package pe.edu.uni.pixelopina.servicio;

import java.util.Set;

/** Moderación automática: bloquea reseñas y comentarios con lenguaje ofensivo. */
public class FiltroLenguaje {

    private static final Set<String> PROHIBIDAS = Set.of(
            "idiota", "imbecil", "estupido", "estupida", "tarado", "mierda", "basura humana", "cállate", "callate");

    public boolean esOfensivo(String texto) {
        if (texto == null) return false;
        String t = AnalizadorSentimiento.normalizar(texto);
        return PROHIBIDAS.stream().map(AnalizadorSentimiento::normalizar)
                .anyMatch(p -> (" " + t.replaceAll("[^a-z0-9 ]", " ") + " ").contains(" " + p + " "));
    }

    public void validar(String texto) {
        if (esOfensivo(texto)) {
            throw new ServicioException("Tu texto contiene lenguaje ofensivo. Por favor, reformúlalo con respeto.");
        }
    }
}
