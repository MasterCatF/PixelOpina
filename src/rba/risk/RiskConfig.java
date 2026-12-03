package rba.risk;

/** Parámetros ajustables del motor RBA y de la política de sesiones. */
public class RiskConfig {
    private volatile int mfaThreshold = 30;
    private volatile int blockThreshold = 75;
    private volatile int maxFailures = 5;
    private volatile int lockMinutes = 15;
    private volatile int failureWindowMinutes = 15;
    private volatile int sessionMinutes = 30;
    private volatile int otpSeconds = 120;
    private volatile int travelSpeedKmh = 1000;

    public int getMfaThreshold() { return mfaThreshold; }
    public void setMfaThreshold(int v) { mfaThreshold = v; }
    public int getBlockThreshold() { return blockThreshold; }
    public void setBlockThreshold(int v) { blockThreshold = v; }
    public int getMaxFailures() { return maxFailures; }
    public void setMaxFailures(int v) { maxFailures = v; }
    public int getLockMinutes() { return lockMinutes; }
    public void setLockMinutes(int v) { lockMinutes = v; }
    public int getFailureWindowMinutes() { return failureWindowMinutes; }
    public void setFailureWindowMinutes(int v) { failureWindowMinutes = v; }
    public int getSessionMinutes() { return sessionMinutes; }
    public void setSessionMinutes(int v) { sessionMinutes = v; }
    public int getOtpSeconds() { return otpSeconds; }
    public void setOtpSeconds(int v) { otpSeconds = v; }
    public int getTravelSpeedKmh() { return travelSpeedKmh; }
    public void setTravelSpeedKmh(int v) { travelSpeedKmh = v; }

    @Override
    public String toString() {
        return "MFA≥" + mfaThreshold + ", bloqueo≥" + blockThreshold + ", maxFallos=" + maxFailures
                + ", bloqueo=" + lockMinutes + "min, sesión=" + sessionMinutes + "min";
    }
}
