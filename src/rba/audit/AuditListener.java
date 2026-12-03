package rba.audit;

import rba.model.AuditEvent;

/** Observador de eventos de auditoría (patrón Observer). */
@FunctionalInterface
public interface AuditListener {
    void onEvent(AuditEvent event);
}
