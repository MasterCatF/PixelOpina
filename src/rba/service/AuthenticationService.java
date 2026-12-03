package rba.service;

import rba.audit.AuditLogger;
import rba.data.UserRepository;
import rba.model.AuthResult;
import rba.model.AuthStatus;
import rba.model.Decision;
import rba.model.EventType;
import rba.model.IpInfo;
import rba.model.LogLevel;
import rba.model.LoginContext;
import rba.model.MfaChallenge;
import rba.model.RiskAssessment;
import rba.model.Role;
import rba.model.Session;
import rba.model.User;
import rba.risk.NetworkDirectory;
import rba.risk.RiskConfig;
import rba.risk.RiskEngine;
import rba.security.PasswordHasher;
import rba.security.PasswordPolicy;
import rba.security.TokenGenerator;
import rba.session.SessionManager;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Fachada (patrón Facade) que orquesta el flujo completo de autenticación basada en riesgo:
 * <ol>
 *   <li>Construye el contexto (IP → geolocalización, dispositivo, hora).</li>
 *   <li>Evalúa el riesgo con {@link RiskEngine}.</li>
 *   <li>Verifica la contraseña con {@link PasswordHasher} (SHA-256 + salt).</li>
 *   <li>Decide: permitir, exigir MFA o bloquear; gestiona bloqueos de cuenta.</li>
 *   <li>Crea la sesión y registra cada paso en la auditoría.</li>
 * </ol>
 */
public class AuthenticationService {

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final String DUMMY_SALT = PasswordHasher.generateSalt();
    private static final int MFA_ATTEMPTS = 3;

    private final UserRepository users;
    private final RiskEngine engine;
    private final SessionManager sessions;
    private final RiskConfig config;
    private final AuditLogger audit = AuditLogger.getInstance();
    private final AuthStats stats = new AuthStats();
    private final Map<String, MfaChallenge> challenges = new HashMap<>();

    public AuthenticationService(UserRepository users, RiskEngine engine, SessionManager sessions, RiskConfig config) {
        this.users = users;
        this.engine = engine;
        this.sessions = sessions;
        this.config = config;
    }

    // =================================================================== login

    /**
     * @param simulatedTime hora simulada del intento, o {@code null} para usar la hora real
     */
    public synchronized AuthResult login(String rawUsername, char[] password, String ip, String device,
                                         LocalDateTime simulatedTime) {
        try {
            LocalDateTime now = LocalDateTime.now();
            String username = rawUsername == null ? "" : rawUsername.trim().toLowerCase(Locale.ROOT);
            IpInfo info = NetworkDirectory.lookup(ip);
            boolean simulated = simulatedTime != null;
            LoginContext ctx = new LoginContext(username, info, device, simulated ? simulatedTime : now, now, simulated);

            audit.info(EventType.LOGIN_ATTEMPT, username, info.ip(), "Dispositivo: " + device + " · "
                    + info.summary() + (simulated ? " · hora simulada " + simulatedTime.format(HM) : ""));

            // 1) Análisis de riesgo
            RiskAssessment ra = engine.assess(ctx);
            engine.registerAttempt(ctx);
            stats.recordAssessment(ra);
            audit.log(levelFor(ra), EventType.RISK_EVALUATED, username, info.ip(),
                    "score=" + ra.score() + "/100 · nivel=" + ra.level().getLabel() + " · decisión="
                            + ra.decision().getLabel() + " · [" + ra.factorSummary() + "]");

            // 2) ¿Existe el usuario? (mensaje genérico para no revelar cuentas válidas)
            Optional<User> found = users.find(username);
            if (found.isEmpty()) {
                PasswordHasher.hash(password, DUMMY_SALT, PasswordHasher.DEFAULT_ITERATIONS); // igualar tiempos
                engine.registerFailure(ctx);
                audit.warn(EventType.UNKNOWN_USER, username, info.ip(), "Intento con usuario inexistente");
                return finish(AuthResult.of(AuthStatus.INVALID_CREDENTIALS,
                        "Usuario o contraseña incorrectos.", ctx, ra));
            }
            User user = found.get();

            // 3) ¿Cuenta bloqueada?
            if (user.isLocked(now)) {
                long mins = Math.max(1, Duration.between(now, user.getLockedUntil()).toMinutes() + 1);
                audit.alert(EventType.LOGIN_FAILED, username, info.ip(),
                        "Intento sobre cuenta bloqueada (desbloqueo en ~" + mins + " min)");
                return finish(AuthResult.of(AuthStatus.ACCOUNT_LOCKED,
                        "La cuenta está bloqueada por intentos fallidos. Intenta de nuevo en ~" + mins
                                + " min o pide a un administrador que la desbloquee.", ctx, ra));
            }

            boolean passwordOk = PasswordHasher.verify(password, user.getSalt(), user.getPasswordHash(), user.getIterations());

            // 4) Riesgo extremo: se bloquea aunque la contraseña sea correcta
            if (ra.decision() == Decision.DENY) {
                if (passwordOk) {
                    audit.critical(EventType.ACCESS_BLOCKED, username, info.ip(),
                            "Contraseña CORRECTA pero riesgo " + ra.score() + "/100 → posible credencial comprometida");
                } else {
                    audit.critical(EventType.ACCESS_BLOCKED, username, info.ip(),
                            "Riesgo " + ra.score() + "/100 y contraseña incorrecta");
                    registerPasswordFailure(user, ctx);
                }
                return finish(AuthResult.of(AuthStatus.BLOCKED_BY_RISK,
                        "Acceso denegado: el intento presenta un riesgo " + ra.level().getLabel().toLowerCase()
                                + " (" + ra.score() + "/100)." + (passwordOk
                                ? " La contraseña era correcta: se recomienda cambiarla."
                                : ""), ctx, ra));
            }

            // 5) Contraseña incorrecta
            if (!passwordOk) {
                return finish(registerPasswordFailure(user, ctx, ra));
            }

            // 6) Riesgo medio: exigir segundo factor
            if (ra.decision() == Decision.CHALLENGE) {
                MfaChallenge ch = new MfaChallenge(TokenGenerator.shortId(), TokenGenerator.otp(), ctx, ra,
                        now.plusSeconds(config.getOtpSeconds()), MFA_ATTEMPTS);
                challenges.put(ch.getId(), ch);
                audit.warn(EventType.MFA_CHALLENGE, username, info.ip(),
                        "OTP enviado al dispositivo registrado · desafío=" + ch.getId() + " · válido "
                                + config.getOtpSeconds() + " s");
                return finish(new AuthResult(AuthStatus.MFA_REQUIRED,
                        "Contraseña correcta, pero el contexto es inusual. Introduce el código de verificación.",
                        ctx, ra, null, ch));
            }

            // 7) Riesgo bajo: acceso directo
            return finish(completeLogin(user, ctx, ra, false));
        } finally {
            if (password != null) Arrays.fill(password, '\0');
        }
    }

    /** Segundo paso: verificación del código OTP. */
    public synchronized AuthResult verifyMfa(String challengeId, String code) {
        MfaChallenge ch = challenges.get(challengeId);
        if (ch == null) {
            return finish(AuthResult.of(AuthStatus.MFA_EXPIRED, "El desafío ya no es válido.", null, null));
        }
        LoginContext ctx = ch.getContext();
        if (ch.isExpired(LocalDateTime.now())) {
            challenges.remove(challengeId);
            audit.warn(EventType.MFA_FAILED, ctx.username(), ctx.ip(), "Desafío expirado sin verificar");
            return finish(AuthResult.of(AuthStatus.MFA_EXPIRED, "El código expiró. Inicia sesión de nuevo.",
                    ctx, ch.getAssessment()));
        }
        String given = code == null ? "" : code.trim();
        boolean ok = MessageDigest.isEqual(given.getBytes(StandardCharsets.US_ASCII),
                ch.getCode().getBytes(StandardCharsets.US_ASCII));
        if (ok) {
            challenges.remove(challengeId);
            stats.recordMfaPassed();
            audit.info(EventType.MFA_SUCCESS, ctx.username(), ctx.ip(), "Segundo factor verificado correctamente");
            Optional<User> u = users.find(ctx.username());
            if (u.isEmpty()) {
                return finish(AuthResult.of(AuthStatus.INVALID_CREDENTIALS, "El usuario ya no existe.", ctx, ch.getAssessment()));
            }
            return finish(completeLogin(u.get(), ctx, ch.getAssessment(), true));
        }
        ch.consumeAttempt();
        if (ch.getAttemptsLeft() <= 0) {
            challenges.remove(challengeId);
            engine.registerFailure(ctx);
            audit.alert(EventType.MFA_FAILED, ctx.username(), ctx.ip(), "Código incorrecto · desafío agotado");
            return finish(AuthResult.of(AuthStatus.MFA_FAILED,
                    "Demasiados códigos incorrectos. El intento ha sido rechazado.", ctx, ch.getAssessment()));
        }
        audit.warn(EventType.MFA_FAILED, ctx.username(), ctx.ip(),
                "Código incorrecto · quedan " + ch.getAttemptsLeft() + " intento(s)");
        return new AuthResult(AuthStatus.MFA_FAILED, "Código incorrecto. Te quedan " + ch.getAttemptsLeft()
                + " intento(s).", ctx, ch.getAssessment(), null, ch);
    }

    public synchronized void cancelMfa(String challengeId) {
        MfaChallenge ch = challenges.remove(challengeId);
        if (ch != null) {
            audit.info(EventType.MFA_FAILED, ch.getContext().username(), ch.getContext().ip(), "Desafío cancelado por el usuario");
        }
    }

    // =================================================================== helpers

    private AuthResult registerPasswordFailure(User user, LoginContext ctx, RiskAssessment ra) {
        boolean locked = registerPasswordFailure(user, ctx);
        if (locked) {
            return AuthResult.of(AuthStatus.ACCOUNT_LOCKED, "Demasiados intentos fallidos. La cuenta se bloqueó durante "
                    + config.getLockMinutes() + " minutos.", ctx, ra);
        }
        int left = config.getMaxFailures() - user.getConsecutiveFailures();
        return AuthResult.of(AuthStatus.INVALID_CREDENTIALS, "Usuario o contraseña incorrectos. Intentos restantes antes del bloqueo: "
                + left + ".", ctx, ra);
    }

    /** @return true si la cuenta quedó bloqueada */
    private boolean registerPasswordFailure(User user, LoginContext ctx) {
        engine.registerFailure(ctx);
        user.setConsecutiveFailures(user.getConsecutiveFailures() + 1);
        boolean locked = user.getConsecutiveFailures() >= config.getMaxFailures();
        if (locked) {
            user.setLockedUntil(LocalDateTime.now().plusMinutes(config.getLockMinutes()));
            user.setConsecutiveFailures(0);
            audit.critical(EventType.ACCOUNT_LOCKED, user.getUsername(), ctx.ip(),
                    config.getMaxFailures() + " fallos consecutivos → bloqueo de " + config.getLockMinutes() + " min");
            sessions.revokeForUser(user.getUsername(), "cuenta bloqueada");
        } else {
            audit.warn(EventType.LOGIN_FAILED, user.getUsername(), ctx.ip(), "Contraseña incorrecta ("
                    + user.getConsecutiveFailures() + "/" + config.getMaxFailures() + ")");
        }
        users.save();
        return locked;
    }

    private AuthResult completeLogin(User user, LoginContext ctx, RiskAssessment ra, boolean mfa) {
        user.setConsecutiveFailures(0);
        user.setLastLogin(LocalDateTime.now());
        user.setLastLoginIp(ctx.ip());
        users.save();
        engine.registerSuccess(ctx);
        Session s = sessions.create(user, ctx, ra.score(), mfa);
        audit.info(EventType.LOGIN_SUCCESS, user.getUsername(), ctx.ip(), "Acceso concedido · riesgo "
                + ra.score() + "/100" + (mfa ? " · con MFA" : "") + " · " + ctx.location().display());
        String msg = "Bienvenido/a, " + user.getFullName() + ". Sesión iniciada" + (mfa ? " tras verificar el segundo factor." : ".");
        return new AuthResult(AuthStatus.SUCCESS, msg, ctx, ra, s, null);
    }

    private AuthResult finish(AuthResult r) {
        stats.recordOutcome(r.status());
        return r;
    }

    private static LogLevel levelFor(RiskAssessment ra) {
        return switch (ra.level()) {
            case LOW -> LogLevel.INFO;
            case MEDIUM -> LogLevel.WARN;
            case HIGH -> LogLevel.ALERT;
            case CRITICAL -> LogLevel.CRITICAL;
        };
    }

    // =================================================================== gestión de usuarios

    public synchronized User registerUser(String rawUsername, String fullName, Role role, char[] password) {
        try {
            String username = rawUsername == null ? "" : rawUsername.trim().toLowerCase(Locale.ROOT);
            if (!username.matches("[a-z0-9._-]{3,20}")) {
                throw new IllegalArgumentException("El usuario debe tener 3-20 caracteres (a-z, 0-9, . _ -).");
            }
            if (users.exists(username)) throw new IllegalArgumentException("El usuario '" + username + "' ya existe.");
            if (fullName == null || fullName.isBlank()) throw new IllegalArgumentException("El nombre es obligatorio.");
            PasswordPolicy.Strength st = PasswordPolicy.evaluate(password);
            if (!st.acceptable()) {
                throw new IllegalArgumentException("La contraseña no cumple la política:\n• " + String.join("\n• ", st.issues()));
            }
            PasswordHasher.HashedPassword hp = PasswordHasher.hash(password);
            User u = new User(username, fullName.trim(), role, hp.salt(), hp.hash(), hp.iterations(), LocalDateTime.now());
            users.put(u);
            audit.info(EventType.USER_CREATED, username, "-", "Rol " + role.getDisplayName() + " · salt "
                    + hp.salt().substring(0, 8) + "… · " + hp.iterations() + " iteraciones SHA-256");
            return u;
        } finally {
            if (password != null) Arrays.fill(password, '\0');
        }
    }

    /** Usado internamente para sembrar usuarios demo sin validar la política. */
    synchronized void seedUser(String username, String fullName, Role role, String password) {
        PasswordHasher.HashedPassword hp = PasswordHasher.hash(password.toCharArray());
        users.put(new User(username, fullName, role, hp.salt(), hp.hash(), hp.iterations(), LocalDateTime.now().minusDays(30)));
    }

    public synchronized void changePassword(String username, char[] newPassword) {
        try {
            User u = users.find(username).orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
            PasswordPolicy.Strength st = PasswordPolicy.evaluate(newPassword);
            if (!st.acceptable()) {
                throw new IllegalArgumentException("La contraseña no cumple la política:\n• " + String.join("\n• ", st.issues()));
            }
            PasswordHasher.HashedPassword hp = PasswordHasher.hash(newPassword);
            u.setCredentials(hp.salt(), hp.hash(), hp.iterations());
            users.save();
            int revoked = sessions.revokeForUser(username, "cambio de contraseña");
            audit.info(EventType.PASSWORD_CHANGED, username, "-", "Nuevo salt generado · " + revoked + " sesión(es) revocadas");
        } finally {
            Arrays.fill(newPassword, '\0');
        }
    }

    public synchronized void unlockUser(String username) {
        users.find(username).ifPresent(u -> {
            u.setLockedUntil(null);
            u.setConsecutiveFailures(0);
            engine.clearFailures(username);
            users.save();
            audit.info(EventType.ACCOUNT_UNLOCKED, username, "-", "Desbloqueo manual por administrador");
        });
    }

    public synchronized boolean deleteUser(String username) {
        boolean ok = users.delete(username);
        if (ok) {
            sessions.revokeForUser(username, "usuario eliminado");
            engine.removeProfile(username);
            audit.warn(EventType.USER_DELETED, username, "-", "Cuenta eliminada");
        }
        return ok;
    }

    public AuthStats.Snapshot getStats() { return stats.snapshot(); }
    public UserRepository getUsers() { return users; }
    public RiskEngine getEngine() { return engine; }
    public SessionManager getSessions() { return sessions; }
    public RiskConfig getConfig() { return config; }
}
