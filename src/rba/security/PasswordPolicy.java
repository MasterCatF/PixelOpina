package rba.security;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Política de contraseñas y medidor de fortaleza. */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;

    private static final Set<String> COMMON = Set.of(
            "123456", "password", "12345678", "qwerty", "123456789", "12345", "111111",
            "1234567", "admin", "contraseña", "password1", "abc123", "iloveyou", "000000",
            "qwerty123", "admin123", "letmein", "welcome", "monkey", "dragon");

    public record Strength(int score, String label, List<String> issues) {
        public boolean acceptable() { return issues.isEmpty(); }
    }

    private PasswordPolicy() { }

    public static Strength evaluate(char[] password) {
        String p = new String(password);
        List<String> issues = new ArrayList<>();
        boolean upper = false, lower = false, digit = false, symbol = false;
        for (char c : password) {
            if (Character.isUpperCase(c)) upper = true;
            else if (Character.isLowerCase(c)) lower = true;
            else if (Character.isDigit(c)) digit = true;
            else symbol = true;
        }
        if (p.length() < MIN_LENGTH) issues.add("Mínimo " + MIN_LENGTH + " caracteres");
        if (!upper) issues.add("Al menos una mayúscula");
        if (!lower) issues.add("Al menos una minúscula");
        if (!digit) issues.add("Al menos un número");
        if (!symbol) issues.add("Al menos un símbolo");
        if (COMMON.contains(p.toLowerCase())) issues.add("Es una contraseña muy común");

        int score = 0;
        if (p.length() >= MIN_LENGTH) score++;
        if (p.length() >= 12) score++;
        if (upper && lower) score++;
        if (digit) score++;
        if (symbol) score++;
        if (COMMON.contains(p.toLowerCase())) score = 0;
        score = Math.min(4, score);
        if (p.isEmpty()) score = 0;

        String label = switch (score) {
            case 0 -> "Muy débil";
            case 1 -> "Débil";
            case 2 -> "Aceptable";
            case 3 -> "Fuerte";
            default -> "Muy fuerte";
        };
        return new Strength(score, label, issues);
    }

    public static boolean isCommon(String password) {
        return COMMON.contains(password.toLowerCase());
    }
}
