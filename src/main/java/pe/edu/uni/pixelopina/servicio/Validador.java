package pe.edu.uni.pixelopina.servicio;

import java.util.regex.Pattern;

/** Validaciones de entrada reutilizadas por los servicios. */
public final class Validador {

    private static final Pattern USUARIO = Pattern.compile("^[A-Za-z0-9_]{3,30}$");
    private static final Pattern CORREO = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private Validador() { }

    public static void nombreUsuario(String valor) {
        if (valor == null || !USUARIO.matcher(valor).matches()) {
            throw new ServicioException("El usuario debe tener de 3 a 30 caracteres: letras, números o guion bajo.");
        }
    }

    public static void correo(String valor) {
        if (valor == null || valor.length() > 100 || !CORREO.matcher(valor).matches()) {
            throw new ServicioException("Ingresa un correo válido.");
        }
    }

    /** Política: mínimo 8 caracteres, al menos una mayúscula, una minúscula y un número. */
    public static void clave(char[] clave) {
        if (clave == null || clave.length < 8) {
            throw new ServicioException("La contraseña debe tener al menos 8 caracteres.");
        }
        boolean may = false, min = false, num = false;
        for (char c : clave) {
            may |= Character.isUpperCase(c);
            min |= Character.isLowerCase(c);
            num |= Character.isDigit(c);
        }
        if (!(may && min && num)) {
            throw new ServicioException("La contraseña debe incluir mayúsculas, minúsculas y números.");
        }
    }

    /** 0 a 4 según la fortaleza (se usa en la barra del formulario de registro). */
    public static int fortalezaClave(String clave) {
        if (clave == null || clave.isEmpty()) return 0;
        int p = 0;
        if (clave.length() >= 8) p++;
        if (clave.length() >= 12) p++;
        if (clave.chars().anyMatch(Character::isUpperCase) && clave.chars().anyMatch(Character::isLowerCase)) p++;
        if (clave.chars().anyMatch(Character::isDigit) && clave.chars().anyMatch(c -> !Character.isLetterOrDigit(c))) p++;
        return p;
    }

    public static void texto(String valor, String campo, int min, int max) {
        int largo = valor == null ? 0 : valor.strip().length();
        if (largo < min || largo > max) {
            throw new ServicioException(campo + " debe tener entre " + min + " y " + max + " caracteres.");
        }
    }

    public static void calificacion(int estrellas) {
        if (estrellas < 1 || estrellas > 5) {
            throw new ServicioException("Elige una calificación de 1 a 5 estrellas.");
        }
    }
}
