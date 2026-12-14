package pe.edu.uni.pixelopina.modelo;

public record Genero(int id, String nombre) {
    @Override
    public String toString() { return nombre; }
}
