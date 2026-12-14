package pe.edu.uni.pixelopina.seguridad;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Hash de contraseñas con PBKDF2-HMAC-SHA256 (recomendado por OWASP).
 * Sal: 16 bytes -> 24 caracteres Base64 (columna salt CHAR(24)).
 * Hash: 32 bytes -> 44 caracteres Base64 (columna hash CHAR(44)).
 */
public final class PasswordHasher {

    public static final int ITERACIONES = 120_000;
    private static final int BYTES_SAL = 16;
    private static final int BITS_HASH = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() { }

    public static String generarSal() {
        byte[] sal = new byte[BYTES_SAL];
        RANDOM.nextBytes(sal);
        return Base64.getEncoder().encodeToString(sal);
    }

    public static String hash(char[] clave, String salBase64) {
        try {
            byte[] sal = Base64.getDecoder().decode(salBase64);
            PBEKeySpec spec = new PBEKeySpec(clave, sal, ITERACIONES, BITS_HASH);
            byte[] h = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            spec.clearPassword();
            return Base64.getEncoder().encodeToString(h);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo calcular el hash", e);
        }
    }

    /** Comparación en tiempo constante para evitar ataques de temporización. */
    public static boolean verificar(char[] clave, String salBase64, String hashEsperado) {
        String calculado = hash(clave, salBase64);
        return MessageDigest.isEqual(calculado.getBytes(), hashEsperado.trim().getBytes());
    }
}
