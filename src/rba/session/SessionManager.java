package rba.session;

import rba.audit.AuditLogger;
import rba.model.EventType;
import rba.model.LoginContext;
import rba.model.Session;
import rba.model.User;
import rba.risk.RiskConfig;
import rba.security.TokenGenerator;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Gestión de sesiones: {@code HashMap<token, Session>} con expiración deslizante. */
public class SessionManager {

    private final Map<String, Session> sessions = new HashMap<>();
    private final RiskConfig config;
    private final AuditLogger audit = AuditLogger.getInstance();

    public SessionManager(RiskConfig config) {
        this.config = config;
    }

    public synchronized Session create(User user, LoginContext ctx, int riskScore, boolean mfa) {
        LocalDateTime now = LocalDateTime.now();
        Session s = new Session(TokenGenerator.sessionToken(), user.getUsername(), user.getRole(), ctx.ipInfo(),
                ctx.device(), riskScore, mfa, now, now.plusMinutes(config.getSessionMinutes()));
        sessions.put(s.getToken(), s);
        audit.info(EventType.SESSION_CREATED, user.getUsername(), ctx.ip(),
                "token=" + s.shortToken() + " · expira " + s.getExpiresAt().toLocalTime().withNano(0)
                        + (mfa ? " · verificada con MFA" : ""));
        return s;
    }

    public synchronized boolean touch(String token) {
        Session s = sessions.get(token);
        if (s == null || s.isExpired(LocalDateTime.now())) return false;
        s.touch(LocalDateTime.now(), Duration.ofMinutes(config.getSessionMinutes()));
        return true;
    }

    public synchronized boolean revoke(String token, String reason) {
        Session s = sessions.remove(token);
        if (s == null) return false;
        audit.warn(EventType.SESSION_REVOKED, s.getUsername(), s.getIpInfo().ip(),
                "token=" + s.shortToken() + " · motivo: " + reason);
        return true;
    }

    public synchronized int revokeForUser(String username, String reason) {
        List<String> tokens = new ArrayList<>();
        for (Session s : sessions.values()) if (s.getUsername().equals(username)) tokens.add(s.getToken());
        tokens.forEach(t -> revoke(t, reason));
        return tokens.size();
    }

    public synchronized int revokeAll(String reason) {
        List<String> tokens = new ArrayList<>(sessions.keySet());
        tokens.forEach(t -> revoke(t, reason));
        return tokens.size();
    }

    /** Elimina las sesiones expiradas y lo registra en la auditoría. */
    public synchronized int purgeExpired() {
        LocalDateTime now = LocalDateTime.now();
        int n = 0;
        Iterator<Session> it = sessions.values().iterator();
        while (it.hasNext()) {
            Session s = it.next();
            if (s.isExpired(now)) {
                it.remove();
                n++;
                audit.info(EventType.SESSION_EXPIRED, s.getUsername(), s.getIpInfo().ip(),
                        "token=" + s.shortToken() + " · expiró por inactividad");
            }
        }
        return n;
    }

    public synchronized List<Session> getActiveSessions() {
        List<Session> list = new ArrayList<>(sessions.values());
        list.sort(Comparator.comparing(Session::getCreatedAt).reversed());
        return list;
    }

    public synchronized int count() { return sessions.size(); }
}
