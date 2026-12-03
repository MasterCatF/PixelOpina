package rba.model;

/** Nivel de riesgo derivado del puntaje (0-100). */
public enum RiskLevel {
    LOW("Bajo"), MEDIUM("Medio"), HIGH("Alto"), CRITICAL("Crítico");

    private final String label;
    RiskLevel(String label) { this.label = label; }
    public String getLabel() { return label; }

    public static RiskLevel fromScore(int score) {
        if (score < 30) return LOW;
        if (score < 60) return MEDIUM;
        if (score < 85) return HIGH;
        return CRITICAL;
    }

    /** Severidad de un factor individual según los puntos que aporta. */
    public static RiskLevel fromFactorPoints(int points) {
        if (points < 10) return LOW;
        if (points < 20) return MEDIUM;
        if (points < 35) return HIGH;
        return CRITICAL;
    }

    @Override public String toString() { return label; }
}
