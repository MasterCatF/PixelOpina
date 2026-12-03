package rba.model;

import java.time.LocalDateTime;
import java.util.List;

/** Resultado del análisis de riesgo de un intento. */
public record RiskAssessment(int score, RiskLevel level, Decision decision,
                             List<RiskFactor> factors, LocalDateTime evaluatedAt) {

    public String factorSummary() {
        if (factors.isEmpty()) return "sin factores de riesgo";
        StringBuilder sb = new StringBuilder();
        for (RiskFactor f : factors) {
            if (!sb.isEmpty()) sb.append(", ");
            sb.append(f.ruleId()).append(f.points() >= 0 ? "+" : "").append(f.points());
        }
        return sb.toString();
    }
}
