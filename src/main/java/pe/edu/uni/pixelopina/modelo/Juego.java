package pe.edu.uni.pixelopina.modelo;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

public record Juego(int id, String titulo, String descripcion, String desarrollador,
                    LocalDate fechaLanzamiento, String portada,
                    ClasificacionEdad clasificacion, List<Genero> generos) {

    public Juego {
        generos = generos == null ? List.of() : List.copyOf(generos);
    }

    public String generosTexto() {
        return generos.stream().map(Genero::nombre).collect(Collectors.joining(", "));
    }

    public boolean tieneGenero(int idGenero) {
        return generos.stream().anyMatch(g -> g.id() == idGenero);
    }

    public Juego conId(int nuevoId) {
        return new Juego(nuevoId, titulo, descripcion, desarrollador, fechaLanzamiento, portada, clasificacion, generos);
    }

    @Override
    public String toString() { return titulo; }
}
