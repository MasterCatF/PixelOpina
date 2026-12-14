package pe.edu.uni.pixelopina.servicio;

import pe.edu.uni.pixelopina.modelo.Sentimiento;

import java.text.Normalizer;
import java.util.Map;
import java.util.Set;

/**
 * Análisis de sentimiento en español basado en léxico (procesamiento de lenguaje natural ligero).
 * Suma pesos de palabras positivas/negativas, invierte la polaridad tras una negación
 * ("no es bueno") y amplifica con intensificadores ("muy", "súper").
 * Sirve para detectar reseñas cuya nota contradice el texto.
 */
public class AnalizadorSentimiento {

    public record Resultado(Sentimiento sentimiento, double puntaje) { }

    private static final Map<String, Double> LEXICO = Map.ofEntries(
            Map.entry("excelente", 2.0), Map.entry("increible", 2.0), Map.entry("genial", 2.0),
            Map.entry("obra", 1.0), Map.entry("maestra", 1.0), Map.entry("encanto", 2.0), Map.entry("encanta", 2.0),
            Map.entry("hermoso", 1.5), Map.entry("hermosos", 1.5), Map.entry("hermosa", 1.5), Map.entry("bonito", 1.0),
            Map.entry("bueno", 1.0), Map.entry("buen", 1.0), Map.entry("buena", 1.0), Map.entry("mejor", 1.5),
            Map.entry("divertido", 1.5), Map.entry("divertidas", 1.5), Map.entry("entretenido", 1.0),
            Map.entry("recomiendo", 1.5), Map.entry("recomendable", 1.5), Map.entry("adictivo", 1.0),
            Map.entry("emocionante", 1.5), Map.entry("memorables", 1.5), Map.entry("perfecto", 2.0),
            Map.entry("relajante", 1.0), Map.entry("tranquilo", 0.5), Map.entry("creativos", 1.0),
            Map.entry("ingenioso", 1.0), Map.entry("inteligentes", 1.0), Map.entry("impresionante", 1.5),
            Map.entry("completo", 1.0), Map.entry("solida", 1.0), Map.entry("interesantes", 1.0),
            Map.entry("atrapa", 1.0), Map.entry("imprescindible", 2.0), Map.entry("gusta", 1.0),
            Map.entry("malo", -1.5), Map.entry("malos", -1.5), Map.entry("mala", -1.5), Map.entry("pesimo", -2.0),
            Map.entry("horrible", -2.0), Map.entry("terrible", -2.0), Map.entry("terribles", -2.0),
            Map.entry("aburrido", -1.5), Map.entry("aburrio", -1.5), Map.entry("repetitivo", -1.0),
            Map.entry("repetitivos", -1.0), Map.entry("decepcionante", -2.0), Map.entry("errores", -1.0),
            Map.entry("lag", -1.0), Map.entry("lento", -0.75), Map.entry("confuso", -1.0), Map.entry("confusa", -1.0),
            Map.entry("pobre", -1.0), Map.entry("cierra", -1.0), Map.entry("roto", -1.5), Map.entry("basura", -2.0),
            Map.entry("odio", -2.0), Map.entry("caro", -0.5), Map.entry("corto", -0.5), Map.entry("dificiles", -0.25),
            Map.entry("falta", -0.5), Map.entry("bugs", -1.5), Map.entry("injusto", -1.0));

    private static final Set<String> NEGACIONES = Set.of("no", "nunca", "jamas", "tampoco", "ni", "sin");
    private static final Set<String> INTENSIFICADORES = Set.of("muy", "super", "demasiado", "totalmente", "realmente", "bastante");

    public Resultado analizar(String texto) {
        if (texto == null || texto.isBlank()) return new Resultado(Sentimiento.NEUTRO, 0);
        String[] palabras = normalizar(texto).split("[^a-z0-9]+");
        double total = 0;
        int ventanaNegacion = 0;
        double multiplicador = 1;
        for (String p : palabras) {
            if (p.isEmpty()) continue;
            if (NEGACIONES.contains(p)) { ventanaNegacion = 3; continue; }
            if (INTENSIFICADORES.contains(p)) { multiplicador = 1.5; continue; }
            Double peso = LEXICO.get(p);
            if (peso != null) {
                double v = peso * multiplicador;
                total += ventanaNegacion > 0 ? -v : v;
                multiplicador = 1;
            }
            if (ventanaNegacion > 0) ventanaNegacion--;
        }
        double puntaje = Math.max(-1, Math.min(1, total / 4.0));
        Sentimiento s = puntaje > 0.15 ? Sentimiento.POSITIVO : puntaje < -0.15 ? Sentimiento.NEGATIVO : Sentimiento.NEUTRO;
        return new Resultado(s, puntaje);
    }

    static String normalizar(String texto) {
        String sinTildes = Normalizer.normalize(texto.toLowerCase(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.replace('ñ', 'n');
    }
}
