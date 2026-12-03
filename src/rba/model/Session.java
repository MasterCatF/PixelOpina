package rba.model;

import java.time.Duration;
import java.time.LocalDateTime;

/** Sesión autenticada activa. */
public class Session {
    private final String token;
    private final String username;
    private final Role role;
    private final IpInfo ipInfo;
    private final String device;
    private final int riskScore;
    private final boolean mfaVerified;
    private final LocalDateTime createdAt;
    private LocalDateTime lastActivity;
    private LocalDateTime expiresAt;

    public Session(String token, String username, Role role, IpInfo ipInfo, String device,
                   int riskScore, boolean mfaVerified, LocalDateTime createdAt, LocalDateTime expiresAt) {
        this.token = token;
        this.username = username;
        this.role = role;
        this.ipInfo = ipInfo;
        this.device = device;
        this.riskScore = riskScore;
        this.mfaVerified = mfaVerified;
        this.createdAt = createdAt;
        this.lastActivity = createdAt;
        this.expiresAt = expiresAt;
    }

    public boolean isExpired(LocalDateTime now) { return !expiresAt.isAfter(now); }

    public long secondsLeft(LocalDateTime now) {
        return Math.max(0, Duration.between(now, expiresAt).getSeconds());
    }

    /** Renueva la sesión (sliding expiration). */
    public void touch(LocalDateTime now, Duration ttl) {
        lastActivity = now;
        expiresAt = now.plus(ttl);
    }

    public String shortToken() {
        return token.substring(0, 10) + "…" + token.substring(token.length() - 6);
    }

    public String getToken() { return token; }
    public String getUsername() { return username; }
    public Role getRole() { return role; }
    public IpInfo getIpInfo() { return ipInfo; }
    public String getDevice() { return device; }
    public int getRiskScore() { return riskScore; }
    public boolean isMfaVerified() { return mfaVerified; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getLastActivity() { return lastActivity; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
}
