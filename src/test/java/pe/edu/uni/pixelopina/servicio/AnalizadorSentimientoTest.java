package pe.edu.uni.pixelopina.servicio;

import org.junit.jupiter.api.Test;
import pe.edu.uni.pixelopina.modelo.Sentimiento;

import static org.junit.jupiter.api.Assertions.*;

class AnalizadorSentimientoTest {

    private final AnalizadorSentimiento a = new AnalizadorSentimiento();

    @Test
    void detectaTextoPositivo() {
        assertEquals(Sentimiento.POSITIVO, a.analizar("Excelente juego, me encantó, muy divertido").sentimiento());
    }

    @Test
    void detectaTextoNegativo() {
        assertEquals(Sentimiento.NEGATIVO, a.analizar("Horrible, aburrido y lleno de bugs").sentimiento());
    }

    @Test
    void laNegacionInvierteLaPolaridad() {
        assertEquals(Sentimiento.NEGATIVO, a.analizar("No es bueno, no es divertido").sentimiento());
    }

    @Test
    void ignoraTildesYMayusculas() {
        assertEquals(Sentimiento.POSITIVO, a.analizar("INCREÍBLE").sentimiento());
    }

    @Test
    void textoSinOpinionEsNeutro() {
        assertEquals(Sentimiento.NEUTRO, a.analizar("Lo jugué el fin de semana en mi casa").sentimiento());
        assertEquals(Sentimiento.NEUTRO, a.analizar("").sentimiento());
    }
}
