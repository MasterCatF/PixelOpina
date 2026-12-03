package rba.ui.panels;

/** Panel que puede refrescar sus datos desde el modelo. */
public interface Refreshable {
    /** Recarga datos (llamado cuando hay nuevos eventos de auditoría). */
    void refresh();

    /** Llamado cada segundo (para cuentas regresivas, relojes, etc.). */
    default void tick() { }
}
