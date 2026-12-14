package pe.edu.uni.pixelopina.dao.memoria;

import java.util.List;

/**
 * Datos de prueba compartidos por el modo demo y por el script SQL
 * (database/pixelopina_bd.sql se generó a partir de estos mismos datos).
 */
public final class DatosSemilla {

    private DatosSemilla() { }

    /** nombre, correo, clave en claro (solo pruebas), rol, rango de edad (código BD). */
    public static final List<String[]> USUARIOS = List.of(
            new String[]{"admin", "admin@pixelopina.test", "Admin12345", "ADMIN", null},
            new String[]{"ana_gamer", "ana@pixelopina.test", "Prueba12345", "USUARIO", "18_24"},
            new String[]{"luis_pro", "luis@pixelopina.test", "Prueba12345", "USUARIO", "25_34"},
            new String[]{"maria_rpg", "maria@pixelopina.test", "Prueba12345", "USUARIO", "18_24"},
            new String[]{"kevin13", "kevin@pixelopina.test", "Prueba12345", "USUARIO", "13_17"},
            new String[]{"sofia_play", "sofia@pixelopina.test", "Prueba12345", "USUARIO", "35_MAS"});

    public static final int[] CLASIFICACIONES = {3, 7, 12, 16, 18};

    public static final String[] GENEROS = {"Aventura", "RPG", "Carreras", "Terror", "Simulación",
            "Acción", "Estrategia", "Deportes", "Puzzle"};

    /** titulo, descripcion, desarrollador, fecha (ISO), id_clasificacion (1..5), ids de género separados por coma. */
    public static final List<String[]> JUEGOS = List.of(
            new String[]{"Reino Perdido", "Explora un reino olvidado lleno de ruinas, magia antigua y secretos.", "Lumen Studio", "2023-03-14", "3", "1,2"},
            new String[]{"Turbo Circuito", "Carreras arcade a toda velocidad en circuitos urbanos y neón.", "Nitro Games", "2022-07-01", "1", "3"},
            new String[]{"Noche Hueca", "Sobrevive hasta el amanecer en una casa que cambia cada noche.", "Umbra Interactive", "2024-10-31", "4", "4,1"},
            new String[]{"Granja Feliz", "Cuida tu propia granja, cultiva, cría animales y decora tu hogar.", "Valle Verde", "2021-05-20", "1", "5"},
            new String[]{"Galaxia Rota", "Comanda una flota estelar y reconstruye una federación dividida.", "Orión Labs", "2024-02-09", "3", "7,6"},
            new String[]{"Gol de Oro", "Fútbol arcade 5 contra 5 con torneos en línea.", "Pampa Sports", "2023-09-15", "1", "8"},
            new String[]{"Crónicas de Ámbar", "RPG por turnos con decisiones que cambian el final de la historia.", "Lumen Studio", "2022-11-25", "3", "2,1"},
            new String[]{"Laberinto Cuántico", "Rompecabezas de física donde cada sala tiene dos realidades.", "Qubit Play", "2023-06-06", "2", "9"},
            new String[]{"Asedio Final", "Acción táctica en tercera persona para defender la última ciudad.", "Hierro Games", "2024-08-22", "5", "6,7"},
            new String[]{"Ciudad Sim 2", "Diseña, gestiona y haz crecer una metrópolis sostenible.", "Valle Verde", "2020-04-17", "1", "5,7"},
            new String[]{"Ecos del Abismo", "Terror psicológico submarino con sonido binaural.", "Umbra Interactive", "2025-01-30", "5", "4"},
            new String[]{"Rally Andino", "Rally realista por los caminos de los Andes con clima dinámico.", "Nitro Games", "2025-04-12", "2", "3,8"});

    /** usuario (1..6), juego (1..12), calificación, título, texto. */
    public static final List<Object[]> RESENAS = List.of(
            new Object[]{2, 1, 5, "Gran historia", "El mundo invita a explorar, la historia es increíble y la música es hermosa."},
            new Object[]{3, 1, 4, "Muy recomendable", "Buen juego, divertido y con un mapa enorme. Algunos jefes son algo repetitivos."},
            new Object[]{4, 1, 5, "Obra maestra", "Excelente diseño de niveles, me encantó cada rincón del reino."},
            new Object[]{2, 2, 3, "Correcto", "Es entretenido un rato pero se vuelve repetitivo después de unas horas."},
            new Object[]{5, 2, 5, "Súper rápido", "Me encanta la velocidad, es muy divertido jugar con amigos."},
            new Object[]{3, 3, 5, "Terror del bueno", "Excelente ambientación, da miedo de verdad y la historia atrapa."},
            new Object[]{6, 3, 2, "No es para mí", "Demasiado oscuro y confuso, me aburrió y los controles son malos."},
            new Object[]{6, 4, 5, "Relajante", "Perfecto para descansar, es tranquilo, bonito y muy entretenido."},
            new Object[]{5, 4, 4, "Bonito", "Me gusta cuidar a los animales, es divertido aunque a veces lento."},
            new Object[]{3, 5, 4, "Estrategia sólida", "Batallas interesantes y buena profundidad, aunque el tutorial es pobre."},
            new Object[]{4, 5, 3, "Le falta algo", "La idea es buena pero el ritmo es lento y la interfaz es confusa."},
            new Object[]{2, 6, 2, "Decepcionante", "Muchos errores en línea, lag constante y servidores terribles."},
            new Object[]{5, 6, 4, "Divertido", "Partidas rápidas y divertidas, ideal para jugar en grupo."},
            new Object[]{4, 7, 5, "El mejor RPG del año", "Historia increíble, personajes memorables y decisiones que importan."},
            new Object[]{2, 7, 5, "Imprescindible", "Excelente, emocionante y muy bien escrito. Lo recomiendo totalmente."},
            new Object[]{3, 8, 4, "Ingenioso", "Puzzles creativos e inteligentes, algunos son muy difíciles."},
            new Object[]{3, 9, 1, "Pésimo", "Horrible optimización, se cierra todo el tiempo y es aburrido."},
            new Object[]{6, 10, 5, "Adictivo", "Muy completo y adictivo, la mejor simulación de ciudades que he jugado."},
            new Object[]{4, 11, 4, "Inquietante", "Ambientación genial y un sonido impresionante, aunque es corto."},
            new Object[]{5, 12, 5, "Paisajes hermosos", "Los paisajes son hermosos y la conducción es excelente."},
            new Object[]{2, 12, 5, "Me aburrió", "Es aburrido y lento, no lo recomiendo."});

    /** reseña (1..n), usuario, texto. */
    public static final List<Object[]> COMENTARIOS = List.of(
            new Object[]{1, 3, "Totalmente de acuerdo, la banda sonora es genial."},
            new Object[]{1, 4, "¿Cuántas horas te tomó terminarlo?"},
            new Object[]{6, 2, "Lo jugué con audífonos y casi me da un infarto."},
            new Object[]{12, 5, "A mí me funcionó bien, quizá era tu conexión."},
            new Object[]{14, 3, "La mejor decisión del juego es la del capítulo final."},
            new Object[]{21, 4, "Tu nota no coincide con lo que escribiste"});
}
