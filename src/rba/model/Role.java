package rba.model;

/** Roles del sistema. Las cuentas privilegiadas suman riesgo extra cuando hay otras señales. */
public enum Role {
    ADMIN("Administrador", 10),
    ANALYST("Analista de Seguridad", 5),
    USER("Usuario estándar", 0);

    private final String displayName;
    private final int privilegeRisk;

    Role(String displayName, int privilegeRisk) {
        this.displayName = displayName;
        this.privilegeRisk = privilegeRisk;
    }

    public String getDisplayName() { return displayName; }
    public int getPrivilegeRisk() { return privilegeRisk; }

    @Override public String toString() { return displayName; }
}
