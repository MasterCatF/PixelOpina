package pe.edu.uni.pixelopina.modelo;

/**
 * Rango de edad declarado por el usuario. Determina la clasificación máxima
 * de juegos que puede ver y reseñar (control parental).
 */
public enum RangoEdad {
    MENOR_13("Menor de 13", 7),
    R13_17("13 a 17", 12),
    R18_24("18 a 24", 18),
    R25_34("25 a 34", 18),
    R35_MAS("35 a más", 18);

    private final String etiqueta;
    private final int edadMaximaJuego;

    RangoEdad(String etiqueta, int edadMaximaJuego) {
        this.etiqueta = etiqueta;
        this.edadMaximaJuego = edadMaximaJuego;
    }

    public String getEtiqueta() { return etiqueta; }

    public int getEdadMaximaJuego() { return edadMaximaJuego; }

    /** Código usado en la base de datos (ej. "18_24"). */
    public String codigoBD() {
        return this == MENOR_13 ? "MENOR_13" : name().substring(1);
    }

    public static RangoEdad desdeCodigoBD(String codigo) {
        if (codigo == null || codigo.isBlank()) return null;
        for (RangoEdad r : values()) {
            if (r.codigoBD().equals(codigo)) return r;
        }
        throw new IllegalArgumentException("Rango de edad desconocido: " + codigo);
    }

    @Override
    public String toString() { return etiqueta; }
}
