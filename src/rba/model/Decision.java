package rba.model;

/** Acción adaptativa que toma el motor RBA según el puntaje de riesgo. */
public enum Decision {
    ALLOW("Permitir acceso"),
    CHALLENGE("Solicitar MFA"),
    DENY("Bloquear acceso");

    private final String label;
    Decision(String label) { this.label = label; }
    public String getLabel() { return label; }
    @Override public String toString() { return label; }
}
