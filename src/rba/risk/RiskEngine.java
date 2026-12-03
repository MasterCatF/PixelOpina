package rba.risk;

import rba.model.Decision;
import rba.model.LoginContext;
import rba.model.RiskAssessment;
import rba.model.RiskFactor;
import rba.model.RiskLevel;
import rba.model.Role;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;

/**
 * Motor de autenticación basada en riesgo.
 *
 * <p>Mantiene el estado de comportamiento con colecciones:</p>
 * <ul>
 *   <li>{@code HashMap<String, Deque<LocalDateTime>>} fallos por usuario (ventana deslizante)</li>
 *   <li>{@code HashMap<String, Deque<IpHit>>} intentos por IP (detección de credential stuffing)</li>
 *   <li>{@code HashMap<String, BehaviorProfile>} perfiles aprendidos por usuario</li>
 *   <li>{@code HashSet<String>} lista negra e IPs de confianza</li>
 * </ul>
 */
public class RiskEngine {

    /** Registro de un intento desde una IP. */
    private record IpHit(LocalDateTime time, String username) { }

    /** Estadísticas acumuladas por IP para el panel de amenazas. */
    public static final class IpStats {
        private int attempts;
        private int failures;
        private int maxScore;
        private final Set<String> users = new HashSet<>();
        public int getAttempts() { return attempts; }
        public int getFailures() { return failures; }
        public int getMaxScore() { return maxScore; }
        public int getDistinctUsers() { return users.size(); }
    }

    private static final int MAX_WINDOW_MINUTES = 60;

    private final RiskConfig config;
    private final Function<String, Role> roleResolver;
    private final List<RiskRule> rules;
    private final Set<String> disabledRules = new HashSet<>();

    private final Map<String, Deque<LocalDateTime>> failuresByUser = new HashMap<>();
    private final Map<String, Deque<IpHit>> hitsByIp = new HashMap<>();
    private final Map<String, BehaviorProfile> profiles = new HashMap<>();
    private final Map<String, IpStats> ipStats = new HashMap<>();
    private final Set<String> blacklist = new HashSet<>();
    private final Set<String> trusted = new HashSet<>();

    public RiskEngine(RiskConfig config, Function<String, Role> roleResolver) {
        this.config = config;
        this.roleResolver = roleResolver;
        this.rules = RiskRules.defaults();
    }

    // ------------------------------------------------------------ evaluación

    public synchronized RiskAssessment assess(LoginContext ctx) {
        BehaviorProfile profile = profiles.getOrDefault(ctx.username(), new BehaviorProfile(ctx.username()));
        List<RiskFactor> factors = new ArrayList<>();
        int score = 0;
        for (RiskRule rule : rules) {
            if (disabledRules.contains(rule.id())) continue;
            Optional<RiskFactor> f = rule.evaluate(ctx, profile, this, score);
            if (f.isPresent()) {
                factors.add(f.get());
                score += f.get().points();
            }
        }
        score = Math.max(0, Math.min(100, score));
        Decision decision;
        if (score >= config.getBlockThreshold()) decision = Decision.DENY;
        else if (score >= config.getMfaThreshold()) decision = Decision.CHALLENGE;
        else decision = Decision.ALLOW;

        IpStats st = ipStats.computeIfAbsent(ctx.ip(), k -> new IpStats());
        st.maxScore = Math.max(st.maxScore, score);

        return new RiskAssessment(score, RiskLevel.fromScore(score), decision,
                Collections.unmodifiableList(factors), LocalDateTime.now());
    }

    // ------------------------------------------------------------ registro de eventos

    /** Registra el intento (antes de evaluar el siguiente) para las reglas de velocidad por IP. */
    public synchronized void registerAttempt(LoginContext ctx) {
        Deque<IpHit> q = hitsByIp.computeIfAbsent(ctx.ip(), k -> new ArrayDeque<>());
        q.addLast(new IpHit(ctx.realTime(), ctx.username()));
        prune(q, ctx.realTime());
        IpStats st = ipStats.computeIfAbsent(ctx.ip(), k -> new IpStats());
        st.attempts++;
        st.users.add(ctx.username());
    }

    public synchronized void registerFailure(LoginContext ctx) {
        Deque<LocalDateTime> q = failuresByUser.computeIfAbsent(ctx.username(), k -> new ArrayDeque<>());
        q.addLast(ctx.realTime());
        ipStats.computeIfAbsent(ctx.ip(), k -> new IpStats()).failures++;
    }

    public synchronized void registerSuccess(LoginContext ctx) {
        failuresByUser.remove(ctx.username());
        profiles.computeIfAbsent(ctx.username(), BehaviorProfile::new).recordSuccess(ctx);
    }

    public synchronized void clearFailures(String username) {
        failuresByUser.remove(username);
    }

    // ------------------------------------------------------------ consultas para reglas

    public synchronized int recentFailures(String username, LocalDateTime now) {
        Deque<LocalDateTime> q = failuresByUser.get(username);
        if (q == null) return 0;
        LocalDateTime from = now.minusMinutes(config.getFailureWindowMinutes());
        while (!q.isEmpty() && q.peekFirst().isBefore(from)) q.pollFirst();
        return q.size();
    }

    /** Número de usuarios distintos (incluyendo el actual) intentados desde una IP. */
    public synchronized int distinctUsersFromIp(String ip, LocalDateTime now, int minutes, String current) {
        Deque<IpHit> q = hitsByIp.get(ip);
        Set<String> users = new HashSet<>();
        users.add(current);
        if (q != null) {
            LocalDateTime from = now.minusMinutes(minutes);
            for (IpHit h : q) if (!h.time().isBefore(from)) users.add(h.username());
        }
        return users.size();
    }

    public synchronized int attemptsFromIp(String ip, LocalDateTime now, int minutes) {
        Deque<IpHit> q = hitsByIp.get(ip);
        if (q == null) return 0;
        LocalDateTime from = now.minusMinutes(minutes);
        int n = 0;
        for (IpHit h : q) if (!h.time().isBefore(from)) n++;
        return n;
    }

    private void prune(Deque<IpHit> q, LocalDateTime now) {
        LocalDateTime from = now.minusMinutes(MAX_WINDOW_MINUTES);
        while (!q.isEmpty() && q.peekFirst().time().isBefore(from)) q.pollFirst();
    }

    public Role roleOf(String username) { return roleResolver.apply(username); }

    // ------------------------------------------------------------ listas negra / confianza

    public synchronized boolean isBlacklisted(String ip) { return blacklist.contains(ip); }
    public synchronized boolean addToBlacklist(String ip) { return blacklist.add(ip); }
    public synchronized boolean removeFromBlacklist(String ip) { return blacklist.remove(ip); }
    public synchronized List<String> getBlacklist() { return new ArrayList<>(new TreeSet<>(blacklist)); }

    public synchronized boolean isTrusted(String ip) { return trusted.contains(ip); }
    public synchronized boolean addTrusted(String ip) { return trusted.add(ip); }
    public synchronized boolean removeTrusted(String ip) { return trusted.remove(ip); }
    public synchronized List<String> getTrusted() { return new ArrayList<>(new TreeSet<>(trusted)); }

    // ------------------------------------------------------------ perfiles / reglas

    public synchronized BehaviorProfile getProfile(String username) { return profiles.get(username); }
    public synchronized BehaviorProfile getOrCreateProfile(String username) {
        return profiles.computeIfAbsent(username, BehaviorProfile::new);
    }
    public synchronized void removeProfile(String username) {
        profiles.remove(username);
        failuresByUser.remove(username);
    }

    public List<RiskRule> getRules() { return rules; }
    public synchronized boolean isRuleEnabled(String id) { return !disabledRules.contains(id); }
    public synchronized void setRuleEnabled(String id, boolean enabled) {
        if (enabled) disabledRules.remove(id); else disabledRules.add(id);
    }

    public synchronized Map<String, IpStats> getIpStats() { return new HashMap<>(ipStats); }

    public RiskConfig getConfig() { return config; }
}
