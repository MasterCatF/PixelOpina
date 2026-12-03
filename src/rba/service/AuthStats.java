package rba.service;

import rba.model.AuthStatus;
import rba.model.RiskAssessment;
import rba.model.RiskLevel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Métricas agregadas de autenticación para el panel de control. */
public class AuthStats {

    public record Snapshot(int total, int success, int failed, int mfaIssued, int mfaPassed, int blocked,
                           int locked, Map<RiskLevel, Integer> byLevel, List<Integer> recentScores) {
        public int successRate() { return total == 0 ? 0 : Math.round(100f * success / total); }
    }

    private static final int MAX_RECENT = 40;

    private int total, success, failed, mfaIssued, mfaPassed, blocked, locked;
    private final Map<RiskLevel, Integer> byLevel = new EnumMap<>(RiskLevel.class);
    private final Deque<Integer> recentScores = new ArrayDeque<>();

    public AuthStats() {
        for (RiskLevel l : RiskLevel.values()) byLevel.put(l, 0);
    }

    synchronized void recordAssessment(RiskAssessment ra) {
        total++;
        byLevel.merge(ra.level(), 1, Integer::sum);
        recentScores.addLast(ra.score());
        if (recentScores.size() > MAX_RECENT) recentScores.pollFirst();
    }

    synchronized void recordOutcome(AuthStatus status) {
        switch (status) {
            case SUCCESS -> success++;
            case INVALID_CREDENTIALS, MFA_FAILED, MFA_EXPIRED -> failed++;
            case MFA_REQUIRED -> mfaIssued++;
            case BLOCKED_BY_RISK -> blocked++;
            case ACCOUNT_LOCKED -> locked++;
        }
    }

    synchronized void recordMfaPassed() { mfaPassed++; }

    public synchronized Snapshot snapshot() {
        return new Snapshot(total, success, failed, mfaIssued, mfaPassed, blocked, locked,
                new EnumMap<>(byLevel), new ArrayList<>(recentScores));
    }
}
