package pe.edu.uni.pixelopina.servicio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FiltroLenguajeTest {

    private final FiltroLenguaje f = new FiltroLenguaje();

    @Test
    void bloqueaInsultos() {
        assertTrue(f.esOfensivo("Eres un IDIOTA"));
        assertThrows(ServicioException.class, () -> f.validar("qué juego tan estúpido"));
    }

    @Test
    void noBloqueaPalabrasQueSoloContienenElInsulto() {
        assertFalse(f.esOfensivo("Me gustó la idiosincrasia de los personajes"));
    }
}
