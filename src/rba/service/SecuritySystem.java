package rba.service;

import rba.audit.AuditLogger;
import rba.data.UserRepository;
import rba.model.EventType;
import rba.model.GeoLocation;
import rba.model.Role;
import rba.model.User;
import rba.risk.DeviceCatalog;
import rba.risk.NetworkDirectory;
import rba.risk.RiskConfig;
import rba.risk.RiskEngine;
import rba.session.SessionManager;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

/** Punto de arranque: construye y conecta todos los componentes y siembra datos de demostración. */
public final class SecuritySystem {

    /** Cuentas de demostración (solo se muestran como ayuda en la interfaz). */
    public record DemoAccount(String username, String password, Role role, String note) { }

    public static final List<DemoAccount> DEMO_ACCOUNTS = List.of(
            new DemoAccount("franco", "Franco2026!", Role.USER, "Lima · Windows/Chrome · 08–22 h"),
            new DemoAccount("admin", "Admin#2026", Role.ADMIN, "Red corporativa · Edge · 08–18 h"),
            new DemoAccount("maria", "Maria#Segura9", Role.ANALYST, "Arequipa · macOS/Safari"),
            new DemoAccount("jperez", "Lima2026$", Role.USER, "Móvil Claro · iPhone"),
            new DemoAccount("invitado", "Invitado*123", Role.USER, "Sin historial previo"));

    private final RiskConfig config = new RiskConfig();
    private final UserRepository users = new UserRepository();
    private final RiskEngine engine;
    private final SessionManager sessions;
    private final AuthenticationService auth;

    public SecuritySystem() {
        AuditLogger audit = AuditLogger.getInstance();
        engine = new RiskEngine(config, u -> users.find(u).map(User::getRole).orElse(null));
        sessions = new SessionManager(config);
        auth = new AuthenticationService(users, engine, sessions, config);

        boolean loaded = users.load();
        if (!loaded) {
            for (DemoAccount d : DEMO_ACCOUNTS) {
                String name = switch (d.username()) {
                    case "franco" -> "Franco";
                    case "admin" -> "Administrador del Sistema";
                    case "maria" -> "María Torres";
                    case "jperez" -> "Juan Pérez";
                    default -> "Cuenta Invitado";
                };
                auth.seedUser(d.username(), name, d.role(), d.password());
            }
        }
        seedBehavior();
        audit.info(EventType.SYSTEM_START, "system", "127.0.0.1",
                (loaded ? "Usuarios cargados de " : "Usuarios demo creados en ") + users.getFile()
                        + " · " + users.findAll().size() + " cuentas · " + config);
    }

    /** Historial de comportamiento simulado para que el motor tenga una "línea base". */
    private void seedBehavior() {
        LocalDateTime yesterday = LocalDateTime.now().minusHours(26);
        GeoLocation lima = NetworkDirectory.lookup("190.12.45.10").location();
        seedProfile("franco", "190.12.45.10", DeviceCatalog.WINDOWS_CHROME, lima, range(8, 22), yesterday);
        seedProfile("franco", "179.6.22.140", DeviceCatalog.ANDROID_APP, lima, range(12, 21), yesterday);
        seedProfile("admin", "10.20.0.15", DeviceCatalog.WINDOWS_EDGE, lima, range(8, 18), yesterday);
        seedProfile("maria", "181.65.200.3", DeviceCatalog.MAC_SAFARI,
                NetworkDirectory.lookup("181.65.200.3").location(), range(9, 19), yesterday);
        seedProfile("jperez", "179.6.22.140", DeviceCatalog.IPHONE, lima, range(7, 23), yesterday);

        engine.addToBlacklist("185.220.101.4");
        engine.addToBlacklist("45.155.205.233");
        engine.addTrusted("10.20.0.15");
    }

    private void seedProfile(String user, String ip, String device, GeoLocation loc, int[] hours, LocalDateTime last) {
        if (!users.exists(user)) return;
        engine.getOrCreateProfile(user).seed(ip, device, loc, hours, last);
    }

    private static int[] range(int from, int to) {
        return IntStream.rangeClosed(from, to).toArray();
    }

    public AuthenticationService getAuth() { return auth; }
    public RiskEngine getEngine() { return engine; }
    public SessionManager getSessions() { return sessions; }
    public UserRepository getUsers() { return users; }
    public RiskConfig getConfig() { return config; }
    public AuditLogger getAudit() { return AuditLogger.getInstance(); }
}
