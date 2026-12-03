package rba.model;

import java.time.LocalDateTime;

/**
 * Contexto de un intento de inicio de sesión.
 *
 * @param attemptTime   hora "de reloj" del intento (puede ser simulada para probar horarios inusuales)
 * @param realTime      instante real en que ocurrió (para ventanas de tiempo y velocidad de viaje)
 * @param simulatedTime indica si attemptTime fue simulada por el usuario
 */
public record LoginContext(String username, IpInfo ipInfo, String device,
                           LocalDateTime attemptTime, LocalDateTime realTime, boolean simulatedTime) {
    public String ip() { return ipInfo.ip(); }
    public GeoLocation location() { return ipInfo.location(); }
}
