package rba.model;

import java.time.LocalDateTime;

/** Desafío de segundo factor (OTP simulado) emitido cuando el riesgo es medio. */
public class MfaChallenge {
    private final String id;
    private final String code;
    private final LoginContext context;
    private final RiskAssessment assessment;
    private final LocalDateTime expiresAt;
    private int attemptsLeft;

    public MfaChallenge(String id, String code, LoginContext context, RiskAssessment assessment,
                        LocalDateTime expiresAt, int attempts) {
        this.id = id;
        this.code = code;
        this.context = context;
        this.assessment = assessment;
        this.expiresAt = expiresAt;
        this.attemptsLeft = attempts;
    }

    public String getId() { return id; }
    public String getCode() { return code; }
    public LoginContext getContext() { return context; }
    public RiskAssessment getAssessment() { return assessment; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public int getAttemptsLeft() { return attemptsLeft; }
    public void consumeAttempt() { attemptsLeft--; }
    public boolean isExpired(LocalDateTime now) { return now.isAfter(expiresAt); }
}
