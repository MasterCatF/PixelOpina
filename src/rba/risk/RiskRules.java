package rba.risk;

import rba.model.GeoLocation;
import rba.model.LoginContext;
import rba.model.NetworkType;
import rba.model.RiskFactor;
import rba.model.Role;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/** Catálogo de reglas de riesgo incluidas en el motor. */
public final class RiskRules {

    private RiskRules() { }

    /** Orden de evaluación: las reglas "modificadoras" van al final porque usan el puntaje parcial. */
    public static List<RiskRule> defaults() {
        return List.of(
                new BlacklistedIp(),
                new AnonymousNetwork(),
                new FailedAttempts(),
                new CredentialStuffing(),
                new IpVelocity(),
                new NoHistory(),
                new NewIp(),
                new NewCountry(),
                new ImpossibleTravel(),
                new UnusualHour(),
                new NewDevice(),
                new PrivilegedAccount(),
                new TrustedNetwork());
    }

    private static Optional<RiskFactor> factor(RiskRule r, String detail, int pts) {
        return Optional.of(new RiskFactor(r.id(), r.name(), detail, pts));
    }

    // ------------------------------------------------------------------ reglas

    static final class BlacklistedIp implements RiskRule {
        public String id() { return "IP_BLACKLIST"; }
        public String name() { return "IP en lista negra"; }
        public String description() { return "La IP de origen está en la lista negra (HashSet) de amenazas conocidas."; }
        public Optional<RiskFactor> evaluate(LoginContext c, BehaviorProfile p, RiskEngine e, int s) {
            return e.isBlacklisted(c.ip())
                    ? factor(this, c.ip() + " figura en la lista negra de amenazas", 100)
                    : Optional.empty();
        }
    }

    static final class AnonymousNetwork implements RiskRule {
        public String id() { return "ANON_NETWORK"; }
        public String name() { return "Red anónima o no confiable"; }
        public String description() { return "Conexión desde Tor, VPN/proxy, datacenter o red no catalogada."; }
        public Optional<RiskFactor> evaluate(LoginContext c, BehaviorProfile p, RiskEngine e, int s) {
            NetworkType t = c.ipInfo().networkType();
            return t.getBaseRisk() > 0
                    ? factor(this, "Tipo de red: " + t.getLabel() + " (" + c.ipInfo().isp() + ")", t.getBaseRisk())
                    : Optional.empty();
        }
    }

    static final class FailedAttempts implements RiskRule {
        public String id() { return "FAILED_ATTEMPTS"; }
        public String name() { return "Intentos fallidos recientes"; }
        public String description() { return "Fallos consecutivos de contraseña en la ventana de tiempo (HashMap usuario → cola de fallos)."; }
        public Optional<RiskFactor> evaluate(LoginContext c, BehaviorProfile p, RiskEngine e, int s) {
            int n = e.recentFailures(c.username(), c.realTime());
            if (n == 0) return Optional.empty();
            return factor(this, n + " fallo(s) en los últimos " + e.getConfig().getFailureWindowMinutes() + " min",
                    Math.min(40, n * 10));
        }
    }

    static final class CredentialStuffing implements RiskRule {
        public String id() { return "CREDENTIAL_STUFFING"; }
        public String name() { return "Múltiples cuentas desde una IP"; }
        public String description() { return "La misma IP intentó acceder a varias cuentas distintas (credential stuffing / password spraying)."; }
        public Optional<RiskFactor> evaluate(LoginContext c, BehaviorProfile p, RiskEngine e, int s) {
            int users = e.distinctUsersFromIp(c.ip(), c.realTime(), 10, c.username());
            if (users >= 6) return factor(this, users + " cuentas distintas desde esta IP en 10 min", 45);
            if (users >= 3) return factor(this, users + " cuentas distintas desde esta IP en 10 min", 30);
            return Optional.empty();
        }
    }

    static final class IpVelocity implements RiskRule {
        public String id() { return "IP_VELOCITY"; }
        public String name() { return "Ráfaga de intentos"; }
        public String description() { return "Demasiados intentos desde la misma IP en muy poco tiempo (fuerza bruta automatizada)."; }
        public Optional<RiskFactor> evaluate(LoginContext c, BehaviorProfile p, RiskEngine e, int s) {
            int n = e.attemptsFromIp(c.ip(), c.realTime(), 2);
            return n >= 8 ? factor(this, n + " intentos desde esta IP en 2 min", 20) : Optional.empty();
        }
    }

    static final class NoHistory implements RiskRule {
        public String id() { return "NO_HISTORY"; }
        public String name() { return "Sin historial de comportamiento"; }
        public String description() { return "El usuario no tiene accesos previos con los que comparar."; }
        public Optional<RiskFactor> evaluate(LoginContext c, BehaviorProfile p, RiskEngine e, int s) {
            return p.hasHistory() ? Optional.empty()
                    : factor(this, "Primer acceso observado: no hay perfil de referencia", 15);
        }
    }

    static final class NewIp implements RiskRule {
        public String id() { return "NEW_IP"; }
        public String name() { return "Dirección IP nueva"; }
        public String description() { return "La IP no está entre las IPs conocidas del usuario (HashSet)."; }
        public Optional<RiskFactor> evaluate(LoginContext c, BehaviorProfile p, RiskEngine e, int s) {
            if (!p.hasHistory() || p.getKnownIps().contains(c.ip())) return Optional.empty();
            return factor(this, c.ip() + " nunca fue usada por este usuario (" + p.getKnownIps().size() + " IPs conocidas)", 15);
        }
    }

    static final class NewCountry implements RiskRule {
        public String id() { return "NEW_COUNTRY"; }
        public String name() { return "País inusual"; }
        public String description() { return "Acceso desde un país en el que el usuario nunca inició sesión."; }
        public Optional<RiskFactor> evaluate(LoginContext c, BehaviorProfile p, RiskEngine e, int s) {
            GeoLocation loc = c.location();
            if (!p.hasHistory() || !loc.isKnown() || p.getKnownCountries().contains(loc.countryCode())) {
                return Optional.empty();
            }
            return factor(this, "Primer acceso desde " + loc.country() + " (países habituales: "
                    + String.join(", ", p.getKnownCountries()) + ")", 20);
        }
    }

    static final class ImpossibleTravel implements RiskRule {
        public String id() { return "IMPOSSIBLE_TRAVEL"; }
        public String name() { return "Viaje imposible"; }
        public String description() { return "La distancia desde el último acceso exitoso no se puede recorrer en el tiempo transcurrido."; }
        public Optional<RiskFactor> evaluate(LoginContext c, BehaviorProfile p, RiskEngine e, int s) {
            GeoLocation last = p.getLastLocation();
            if (last == null || p.getLastSuccessReal() == null || !c.location().isKnown()) return Optional.empty();
            double km = last.distanceKm(c.location());
            if (km < 500) return Optional.empty();
            long secs = Math.max(1, Duration.between(p.getLastSuccessReal(), c.realTime()).getSeconds());
            double hours = secs / 3600.0;
            double speed = km / hours;
            if (speed <= e.getConfig().getTravelSpeedKmh()) return Optional.empty();
            String elapsed = secs < 3600 ? (secs / 60) + " min " + (secs % 60) + " s" : String.format("%.1f h", hours);
            return factor(this, String.format("%s → %s: %,.0f km en %s (≈ %,.0f km/h)",
                    last.city(), c.location().city(), km, elapsed, speed), 40);
        }
    }

    static final class UnusualHour implements RiskRule {
        public String id() { return "UNUSUAL_HOUR"; }
        public String name() { return "Horario inusual"; }
        public String description() { return "Acceso en horario nocturno (00:00–05:59) o fuera del patrón horario del usuario."; }
        public Optional<RiskFactor> evaluate(LoginContext c, BehaviorProfile p, RiskEngine e, int s) {
            int h = c.attemptTime().getHour();
            boolean night = h <= 5;
            boolean atypical = p.hasHistory() && !p.isTypicalHour(h);
            if (!night && !atypical) return Optional.empty();
            int pts = (night ? 20 : 0) + (atypical ? 10 : 0);
            String detail = String.format("Hora del intento %02d:%02d", h, c.attemptTime().getMinute())
                    + (night ? " · franja nocturna" : "")
                    + (atypical ? " · el usuario nunca accede a esta hora" : "");
            return factor(this, detail, pts);
        }
    }

    static final class NewDevice implements RiskRule {
        public String id() { return "NEW_DEVICE"; }
        public String name() { return "Dispositivo desconocido"; }
        public String description() { return "Huella de dispositivo nueva o cliente automatizado (bot, script)."; }
        public Optional<RiskFactor> evaluate(LoginContext c, BehaviorProfile p, RiskEngine e, int s) {
            if (DeviceCatalog.isAutomated(c.device())) {
                return factor(this, "Cliente automatizado detectado: " + c.device(), 30);
            }
            if (p.hasHistory() && !p.getKnownDevices().contains(c.device())) {
                return factor(this, "Primera vez con " + c.device(), 15);
            }
            return Optional.empty();
        }
    }

    static final class PrivilegedAccount implements RiskRule {
        public String id() { return "PRIVILEGED"; }
        public String name() { return "Cuenta privilegiada"; }
        public String description() { return "Si ya hay señales de riesgo, las cuentas con privilegios elevados suman puntos extra."; }
        public Optional<RiskFactor> evaluate(LoginContext c, BehaviorProfile p, RiskEngine e, int s) {
            Role role = e.roleOf(c.username());
            if (role == null || role.getPrivilegeRisk() == 0 || s <= 0) return Optional.empty();
            return factor(this, "Rol " + role.getDisplayName() + " con señales de riesgo activas", role.getPrivilegeRisk());
        }
    }

    static final class TrustedNetwork implements RiskRule {
        public String id() { return "TRUSTED_NETWORK"; }
        public String name() { return "Red de confianza"; }
        public String description() { return "Mitigante: la IP pertenece a la red corporativa o a la lista de IPs de confianza."; }
        public Optional<RiskFactor> evaluate(LoginContext c, BehaviorProfile p, RiskEngine e, int s) {
            boolean trusted = e.isTrusted(c.ip()) || c.ipInfo().networkType() == NetworkType.CORPORATE;
            if (!trusted || e.isBlacklisted(c.ip())) return Optional.empty();
            return factor(this, "Origen en red de confianza (" + c.ipInfo().isp() + ")", -15);
        }
    }
}
