package rba.model;

import java.time.LocalDateTime;

/**
 * Usuario del sistema. Nunca almacena la contraseña en texto plano:
 * solo el salt (Base64) y el hash SHA-256 iterado (hexadecimal).
 */
public class User {
    private final String username;
    private String fullName;
    private Role role;
    private String salt;
    private String passwordHash;
    private int iterations;
    private final LocalDateTime createdAt;
    private LocalDateTime lockedUntil;
    private int consecutiveFailures;
    private LocalDateTime lastLogin;
    private String lastLoginIp;

    public User(String username, String fullName, Role role, String salt, String passwordHash,
                int iterations, LocalDateTime createdAt) {
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.salt = salt;
        this.passwordHash = passwordHash;
        this.iterations = iterations;
        this.createdAt = createdAt;
    }

    public boolean isLocked(LocalDateTime now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public String getSalt() { return salt; }
    public String getPasswordHash() { return passwordHash; }
    public int getIterations() { return iterations; }
    public void setCredentials(String salt, String hash, int iterations) {
        this.salt = salt;
        this.passwordHash = hash;
        this.iterations = iterations;
    }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getLockedUntil() { return lockedUntil; }
    public void setLockedUntil(LocalDateTime lockedUntil) { this.lockedUntil = lockedUntil; }
    public int getConsecutiveFailures() { return consecutiveFailures; }
    public void setConsecutiveFailures(int n) { this.consecutiveFailures = n; }
    public LocalDateTime getLastLogin() { return lastLogin; }
    public void setLastLogin(LocalDateTime lastLogin) { this.lastLogin = lastLogin; }
    public String getLastLoginIp() { return lastLoginIp; }
    public void setLastLoginIp(String lastLoginIp) { this.lastLoginIp = lastLoginIp; }
}
