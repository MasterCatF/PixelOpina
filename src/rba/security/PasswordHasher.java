package rba.security;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/**
 * Hashing de contraseñas con SHA-256 + salt aleatorio + iteraciones (key stretching).
 *
 * <pre>
 *   h0 = SHA-256( salt || password )
 *   hi = SHA-256( h(i-1) || salt )      para i = 1 .. iteraciones-1
 * </pre>
 *
 * El salt (16 bytes de SecureRandom) hace que dos usuarios con la misma contraseña tengan
 * hashes distintos e inutiliza las tablas rainbow. Las iteraciones encarecen la fuerza bruta.
 * La comparación se hace en tiempo constante para evitar ataques de temporización.
 */
public final class PasswordHasher {

    public static final String ALGORITHM = "SHA-256";
    public static final int DEFAULT_ITERATIONS = 10_000;
    public static final int SALT_BYTES = 16;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    /** Credencial lista para almacenar. */
    public record HashedPassword(String salt, String hash, int iterations) { }

    private PasswordHasher() { }

    public static String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static HashedPassword hash(char[] password) {
        String salt = generateSalt();
        return new HashedPassword(salt, hash(password, salt, DEFAULT_ITERATIONS), DEFAULT_ITERATIONS);
    }

    public static String hash(char[] password, String saltBase64, int iterations) {
        byte[] salt = Base64.getDecoder().decode(saltBase64);
        byte[] pwd = toUtf8(password);
        try {
            MessageDigest md = MessageDigest.getInstance(ALGORITHM);
            md.update(salt);
            md.update(pwd);
            byte[] h = md.digest();
            for (int i = 1; i < iterations; i++) {
                md.update(h);
                md.update(salt);
                h = md.digest();
            }
            return toHex(h);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible en esta JVM", e);
        } finally {
            Arrays.fill(pwd, (byte) 0); // no dejar la contraseña en memoria
        }
    }

    /** Verifica una contraseña comparando en tiempo constante. */
    public static boolean verify(char[] password, String saltBase64, String expectedHex, int iterations) {
        String candidate = hash(password, saltBase64, iterations);
        return MessageDigest.isEqual(
                candidate.getBytes(StandardCharsets.US_ASCII),
                expectedHex.getBytes(StandardCharsets.US_ASCII));
    }

    /** SHA-256 simple sin salt (solo para demostraciones del laboratorio). */
    public static String sha256Hex(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance(ALGORITHM);
            return toHex(md.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String toHex(byte[] bytes) {
        char[] out = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xFF;
            out[i * 2] = HEX[v >>> 4];
            out[i * 2 + 1] = HEX[v & 0x0F];
        }
        return new String(out);
    }

    /** Cuenta cuántos bits difieren entre dos hashes hex (efecto avalancha). */
    public static int bitDifference(String hexA, String hexB) {
        int n = Math.min(hexA.length(), hexB.length());
        int diff = 0;
        for (int i = 0; i < n; i++) {
            int a = Character.digit(hexA.charAt(i), 16);
            int b = Character.digit(hexB.charAt(i), 16);
            diff += Integer.bitCount(a ^ b);
        }
        return diff;
    }

    private static byte[] toUtf8(char[] chars) {
        ByteBuffer bb = StandardCharsets.UTF_8.encode(CharBuffer.wrap(chars));
        byte[] bytes = Arrays.copyOfRange(bb.array(), bb.position(), bb.limit());
        Arrays.fill(bb.array(), (byte) 0);
        return bytes;
    }
}
