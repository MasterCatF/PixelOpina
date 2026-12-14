package pe.edu.uni.pixelopina.modelo;

import java.time.LocalDateTime;

public record Comentario(int id, int idResena, int idUsuario, String nombreUsuario,
                         String texto, LocalDateTime fecha) {
    public Comentario conId(int nuevoId) {
        return new Comentario(nuevoId, idResena, idUsuario, nombreUsuario, texto, fecha);
    }
}
