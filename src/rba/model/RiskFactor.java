package rba.model;

/** Un factor individual que aporta (o resta, si es mitigante) puntos al riesgo total. */
public record RiskFactor(String ruleId, String title, String detail, int points) {
    public RiskLevel severity() { return RiskLevel.fromFactorPoints(Math.abs(points)); }
    public boolean isMitigating() { return points < 0; }
}
