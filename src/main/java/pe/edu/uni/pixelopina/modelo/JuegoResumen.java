package pe.edu.uni.pixelopina.modelo;

/**
 * Juego con sus métricas (equivale a la vista V_JUEGO_RESUMEN).
 * puntajePonderado usa la fórmula bayesiana de IMDb para que un juego con una sola
 * reseña de 5 estrellas no supere a uno con cien reseñas de 4.8.
 */
public record JuegoResumen(Juego juego, double promedio, int totalResenas, double puntajePonderado) {
}
