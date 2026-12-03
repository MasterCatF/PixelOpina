package rba.model;

/** Respuesta del servicio de autenticación hacia la interfaz. */
public record AuthResult(AuthStatus status, String message, LoginContext context,
                         RiskAssessment assessment, Session session, MfaChallenge challenge) {

    public static AuthResult of(AuthStatus status, String message, LoginContext ctx, RiskAssessment ra) {
        return new AuthResult(status, message, ctx, ra, null, null);
    }
}
