package rba.model;

/** Tipos de eventos de seguridad registrados por la auditoría. */
public enum EventType {
    SYSTEM_START("Inicio del sistema"),
    SYSTEM_STOP("Cierre del sistema"),
    LOGIN_ATTEMPT("Intento de inicio de sesión"),
    RISK_EVALUATED("Riesgo evaluado"),
    LOGIN_SUCCESS("Inicio de sesión exitoso"),
    LOGIN_FAILED("Inicio de sesión fallido"),
    UNKNOWN_USER("Usuario inexistente"),
    MFA_CHALLENGE("Desafío MFA emitido"),
    MFA_SUCCESS("MFA verificado"),
    MFA_FAILED("MFA fallido"),
    ACCOUNT_LOCKED("Cuenta bloqueada"),
    ACCOUNT_UNLOCKED("Cuenta desbloqueada"),
    ACCESS_BLOCKED("Acceso bloqueado por riesgo"),
    SESSION_CREATED("Sesión creada"),
    SESSION_EXPIRED("Sesión expirada"),
    SESSION_REVOKED("Sesión revocada"),
    USER_CREATED("Usuario creado"),
    USER_DELETED("Usuario eliminado"),
    PASSWORD_CHANGED("Contraseña cambiada"),
    IP_BLACKLISTED("IP añadida a lista negra"),
    IP_UNBLACKLISTED("IP retirada de lista negra"),
    CONFIG_CHANGED("Configuración modificada"),
    ATTACK_SIMULATION("Simulación de ataque");

    private final String label;
    EventType(String label) { this.label = label; }
    public String getLabel() { return label; }
}
