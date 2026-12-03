package rba.risk;

import rba.model.LoginContext;
import rba.model.RiskFactor;

import java.util.Optional;

/**
 * Regla de análisis de riesgo (patrón Strategy). Cada regla inspecciona el contexto del
 * intento y, si detecta una anomalía, devuelve un {@link RiskFactor} con sus puntos.
 */
public interface RiskRule {

    String id();

    String name();

    String description();

    /**
     * @param ctx          contexto del intento
     * @param profile      perfil de comportamiento del usuario (nunca null)
     * @param engine       motor, para consultar contadores de fallos, IPs, etc.
     * @param partialScore puntaje acumulado por las reglas anteriores
     */
    Optional<RiskFactor> evaluate(LoginContext ctx, BehaviorProfile profile, RiskEngine engine, int partialScore);
}
