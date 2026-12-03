package rba.risk;

import rba.model.GeoLocation;
import rba.model.LoginContext;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Perfil de comportamiento aprendido de un usuario a partir de sus accesos exitosos.
 * Se apoya en {@link Set} (HashSet) para búsquedas O(1) de IPs, dispositivos y países conocidos.
 */
public class BehaviorProfile {

    private final String username;
    private final Set<String> knownIps = new LinkedHashSet<>();
    private final Set<String> knownDevices = new LinkedHashSet<>();
    private final Set<String> knownCountries = new LinkedHashSet<>();
    private final int[] hourHistogram = new int[24];
    private GeoLocation lastLocation;
    private LocalDateTime lastSuccessReal;
    private String lastIp;
    private int successCount;

    public BehaviorProfile(String username) {
        this.username = username;
    }

    public boolean hasHistory() { return successCount > 0; }

    /** Una hora es típica si el usuario (o una hora vecina) tiene accesos en ella. */
    public boolean isTypicalHour(int hour) {
        if (successCount < 5) return true; // poco historial: no penalizar aún
        return hourHistogram[hour] + hourHistogram[(hour + 23) % 24] + hourHistogram[(hour + 1) % 24] > 0;
    }

    public void recordSuccess(LoginContext ctx) {
        knownIps.add(ctx.ip());
        knownDevices.add(ctx.device());
        if (ctx.location().isKnown()) {
            knownCountries.add(ctx.location().countryCode());
            lastLocation = ctx.location();
        }
        hourHistogram[ctx.attemptTime().getHour()]++;
        lastSuccessReal = ctx.realTime();
        lastIp = ctx.ip();
        successCount++;
    }

    /** Usado para sembrar historial inicial de demostración. */
    public void seed(String ip, String device, GeoLocation loc, int[] hours, LocalDateTime lastSuccess) {
        knownIps.add(ip);
        knownDevices.add(device);
        if (loc.isKnown()) {
            knownCountries.add(loc.countryCode());
            lastLocation = loc;
        }
        for (int h : hours) {
            hourHistogram[h] += 3;
            successCount += 3;
        }
        lastSuccessReal = lastSuccess;
        lastIp = ip;
    }

    public String getUsername() { return username; }
    public Set<String> getKnownIps() { return Collections.unmodifiableSet(knownIps); }
    public Set<String> getKnownDevices() { return Collections.unmodifiableSet(knownDevices); }
    public Set<String> getKnownCountries() { return Collections.unmodifiableSet(knownCountries); }
    public int[] getHourHistogram() { return hourHistogram.clone(); }
    public GeoLocation getLastLocation() { return lastLocation; }
    public LocalDateTime getLastSuccessReal() { return lastSuccessReal; }
    public String getLastIp() { return lastIp; }
    public int getSuccessCount() { return successCount; }
}
