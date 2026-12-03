package rba.audit;

import rba.model.AuditEvent;
import rba.model.EventType;
import rba.model.LogLevel;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Registro de auditoría de seguridad.
 *
 * <ul>
 *   <li><b>Singleton</b>: una única instancia escribe en el archivo de log.</li>
 *   <li><b>Observer</b>: la interfaz se suscribe para mostrar los eventos en vivo.</li>
 * </ul>
 *
 * Cada evento se escribe en {@code logs/security-audit-AAAA-MM-DD.log} con marca de tiempo
 * {@link LocalDateTime} en formato {@code yyyy-MM-dd HH:mm:ss.SSS}.
 */
public final class AuditLogger {

    public static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private static final int MAX_IN_MEMORY = 5000;

    private static volatile AuditLogger instance;

    private final Path logDir = Paths.get("logs");
    private final List<AuditEvent> events = new ArrayList<>();
    private final List<AuditListener> listeners = new CopyOnWriteArrayList<>();
    private final AtomicLong sequence = new AtomicLong();
    private LocalDate currentDate;
    private BufferedWriter writer;

    private AuditLogger() {
        try {
            Files.createDirectories(logDir);
        } catch (IOException e) {
            System.err.println("No se pudo crear la carpeta de logs: " + e.getMessage());
        }
    }

    public static AuditLogger getInstance() {
        if (instance == null) {
            synchronized (AuditLogger.class) {
                if (instance == null) instance = new AuditLogger();
            }
        }
        return instance;
    }

    public void addListener(AuditListener l) { listeners.add(l); }
    public void removeListener(AuditListener l) { listeners.remove(l); }

    public AuditEvent info(EventType t, String user, String ip, String details) { return log(LogLevel.INFO, t, user, ip, details); }
    public AuditEvent warn(EventType t, String user, String ip, String details) { return log(LogLevel.WARN, t, user, ip, details); }
    public AuditEvent alert(EventType t, String user, String ip, String details) { return log(LogLevel.ALERT, t, user, ip, details); }
    public AuditEvent critical(EventType t, String user, String ip, String details) { return log(LogLevel.CRITICAL, t, user, ip, details); }

    public AuditEvent log(LogLevel level, EventType type, String user, String ip, String details) {
        AuditEvent ev = new AuditEvent(sequence.incrementAndGet(), LocalDateTime.now(), level, type,
                user == null ? "-" : user, ip == null ? "-" : ip, details == null ? "" : details);
        synchronized (this) {
            events.add(ev);
            if (events.size() > MAX_IN_MEMORY) events.remove(0);
            write(ev);
        }
        for (AuditListener l : listeners) {
            try {
                l.onEvent(ev);
            } catch (RuntimeException ex) {
                System.err.println("Listener de auditoría falló: " + ex.getMessage());
            }
        }
        return ev;
    }

    /** Formato de una línea del archivo de log. */
    public static String format(AuditEvent e) {
        return String.format("[%s] [%-8s] [%-18s] user=%-12s ip=%-16s | %s",
                e.timestamp().format(TS), e.level(), e.type(), e.username(), e.ip(), e.details());
    }

    private void write(AuditEvent ev) {
        try {
            LocalDate today = ev.timestamp().toLocalDate();
            if (writer == null || !today.equals(currentDate)) {
                if (writer != null) writer.close();
                currentDate = today;
                boolean isNew = !Files.exists(getCurrentLogFile());
                writer = Files.newBufferedWriter(getCurrentLogFile(), StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                if (isNew) {
                    writer.write("# ==== Sentinel RBA · Registro de auditoría de seguridad · " + today + " ====");
                    writer.newLine();
                    writer.write("# Formato: [timestamp] [nivel] [evento] user=… ip=… | detalle");
                    writer.newLine();
                }
            }
            writer.write(format(ev));
            writer.newLine();
            writer.flush();
        } catch (IOException e) {
            System.err.println("Error escribiendo log de auditoría: " + e.getMessage());
        }
    }

    public synchronized List<AuditEvent> getEvents() {
        return Collections.unmodifiableList(new ArrayList<>(events));
    }

    public synchronized void exportCsv(Path target) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            w.write("secuencia,timestamp,nivel,evento,usuario,ip,detalle");
            w.newLine();
            for (AuditEvent e : events) {
                w.write(e.sequence() + "," + e.timestamp().format(TS) + "," + e.level() + "," + e.type() + ","
                        + csv(e.username()) + "," + csv(e.ip()) + "," + csv(e.details()));
                w.newLine();
            }
        }
    }

    private static String csv(String s) {
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    public Path getLogDirectory() { return logDir.toAbsolutePath(); }

    public Path getCurrentLogFile() {
        LocalDate d = currentDate != null ? currentDate : LocalDate.now();
        return logDir.resolve("security-audit-" + d + ".log").toAbsolutePath();
    }

    public synchronized void close() {
        try {
            if (writer != null) writer.close();
        } catch (IOException ignored) {
        }
    }
}
