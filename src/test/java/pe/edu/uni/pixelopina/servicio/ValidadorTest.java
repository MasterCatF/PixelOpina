package pe.edu.uni.pixelopina.servicio;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ValidadorTest {

    @ParameterizedTest
    @ValueSource(strings = {"ab", "con espacio", "ñandú", "a-b-c"})
    void rechazaNombresDeUsuarioInvalidos(String nombre) {
        assertThrows(ServicioException.class, () -> Validador.nombreUsuario(nombre));
    }

    @Test
    void aceptaNombreValido() {
        assertDoesNotThrow(() -> Validador.nombreUsuario("ana_gamer"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"corta1A", "sinnumeros", "SINMINUS123", "sinmayus123"})
    void rechazaClavesDebiles(String clave) {
        assertThrows(ServicioException.class, () -> Validador.clave(clave.toCharArray()));
    }

    @Test
    void validaCorreo() {
        assertDoesNotThrow(() -> Validador.correo("ana@uni.edu.pe"));
        assertThrows(ServicioException.class, () -> Validador.correo("ana@"));
    }

    @Test
    void calificacionFueraDeRango() {
        assertThrows(ServicioException.class, () -> Validador.calificacion(0));
        assertThrows(ServicioException.class, () -> Validador.calificacion(6));
        assertDoesNotThrow(() -> Validador.calificacion(5));
    }

    @Test
    void fortalezaCreceConLaComplejidad() {
        assertTrue(Validador.fortalezaClave("abc") < Validador.fortalezaClave("Abcdefgh12!xyz"));
        assertEquals(4, Validador.fortalezaClave("Abcdefgh12!xyz"));
    }
}
