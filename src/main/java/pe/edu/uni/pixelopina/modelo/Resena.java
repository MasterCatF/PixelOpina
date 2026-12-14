package pe.edu.uni.pixelopina.modelo;

import java.time.LocalDateTime;

/**
 * Reseña de un usuario sobre un juego (1 a 5 estrellas).
 * Incluye nombre de usuario y título del juego para mostrarlos sin consultas extra.
 */
public record Resena(int id, int idUsuario, String nombreUsuario, int idJuego, String tituloJuego,
                     int calificacion, String titulo, String texto, LocalDateTime fecha,
                     Sentimiento sentimiento) {

    public Resena conId(int nuevoId) {
        return new Resena(nuevoId, idUsuario, nombreUsuario, idJuego, tituloJuego, calificacion, titulo, texto, fecha, sentimiento);
    }

    /** True si el texto contradice la nota (ej. 5 estrellas con texto negativo). */
    public boolean esIncoherente() {
        if (sentimiento == null) return false;
        return (calificacion >= 4 && sentimiento == Sentimiento.NEGATIVO)
                || (calificacion <= 2 && sentimiento == Sentimiento.POSITIVO);
    }
}
