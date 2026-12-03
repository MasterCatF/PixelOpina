package rba.model;

/** Resultado final de un intento de autenticación. */
public enum AuthStatus {
    SUCCESS("Acceso concedido", true),
    MFA_REQUIRED("Verificación adicional requerida", false),
    INVALID_CREDENTIALS("Credenciales inválidas", false),
    ACCOUNT_LOCKED("Cuenta bloqueada temporalmente", false),
    BLOCKED_BY_RISK("Acceso bloqueado por riesgo", false),
    MFA_FAILED("Código MFA incorrecto", false),
    MFA_EXPIRED("Desafío MFA expirado", false);

    private final String label;
    private final boolean granted;
    AuthStatus(String label, boolean granted) { this.label = label; this.granted = granted; }
    public String getLabel() { return label; }
    public boolean isGranted() { return granted; }
    @Override public String toString() { return label; }
}
