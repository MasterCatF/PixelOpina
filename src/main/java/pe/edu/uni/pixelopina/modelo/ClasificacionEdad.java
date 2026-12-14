package pe.edu.uni.pixelopina.modelo;

/** Clasificación por edad mínima (estilo PEGI: 3, 7, 12, 16, 18). */
public record ClasificacionEdad(int id, int edadMinima) {
    @Override
    public String toString() { return "+" + edadMinima; }
}
