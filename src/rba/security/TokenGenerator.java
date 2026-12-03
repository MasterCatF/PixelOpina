package rba.security;

import java.security.SecureRandom;

/** Generación de tokens de sesión y códigos OTP con un generador criptográficamente seguro. */
public final class TokenGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();

    private TokenGenerator() { }

    /** Token de sesión de 256 bits en hexadecimal. */
    public static String sessionToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return PasswordHasher.toHex(bytes);
    }

    /** Identificador corto para desafíos. */
    public static String shortId() {
        byte[] bytes = new byte[8];
        RANDOM.nextBytes(bytes);
        return PasswordHasher.toHex(bytes);
    }

    /** Código OTP numérico de 6 dígitos. */
    public static String otp() {
        return String.format("%06d", RANDOM.nextInt(1_000_000));
    }
}
