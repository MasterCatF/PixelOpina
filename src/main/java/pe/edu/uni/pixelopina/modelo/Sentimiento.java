package pe.edu.uni.pixelopina.modelo;

/** Resultado del análisis de sentimiento de una reseña. */
public enum Sentimiento {
    POSITIVO("Positivo", "▲"),
    NEUTRO("Neutro", "●"),
    NEGATIVO("Negativo", "▼");

    private final String etiqueta;
    private final String icono;

    Sentimiento(String etiqueta, String icono) {
        this.etiqueta = etiqueta;
        this.icono = icono;
    }

    public String getEtiqueta() { return etiqueta; }

    public String getIcono() { return icono; }
}
