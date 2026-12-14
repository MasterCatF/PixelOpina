package pe.edu.uni.pixelopina.seguridad;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordHasherTest {

    @Test
    void hashYSalCabenEnLasColumnasDeLaBase() {
        String sal = PasswordHasher.generarSal();
        String hash = PasswordHasher.hash("Admin12345".toCharArray(), sal);
        assertEquals(24, sal.length(), "salt CHAR(24)");
        assertEquals(44, hash.length(), "hash CHAR(44)");
    }

    @Test
    void verificaClaveCorrectaYRechazaIncorrecta() {
        String sal = PasswordHasher.generarSal();
        String hash = PasswordHasher.hash("Prueba12345".toCharArray(), sal);
        assertTrue(PasswordHasher.verificar("Prueba12345".toCharArray(), sal, hash));
        assertFalse(PasswordHasher.verificar("prueba12345".toCharArray(), sal, hash));
    }

    @Test
    void mismaClaveConDistintaSalProduceHashDistinto() {
        String a = PasswordHasher.hash("Clave123".toCharArray(), PasswordHasher.generarSal());
        String b = PasswordHasher.hash("Clave123".toCharArray(), PasswordHasher.generarSal());
        assertNotEquals(a, b);
    }
}
