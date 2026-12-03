package rba.model;

import java.time.LocalDateTime;

/** Evento de auditoría inmutable con marca de tiempo (LocalDateTime). */
public record AuditEvent(long sequence, LocalDateTime timestamp, LogLevel level, EventType type,
                         String username, String ip, String details) {
}
