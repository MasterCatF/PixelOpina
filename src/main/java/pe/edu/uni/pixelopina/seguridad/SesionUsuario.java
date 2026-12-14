package pe.edu.uni.pixelopina.seguridad;

import pe.edu.uni.pixelopina.modelo.Usuario;

/** Usuario que inició sesión (Singleton simple, la app es de escritorio y monousuario). */
public final class SesionUsuario {

    private static Usuario actual;

    private SesionUsuario() { }

    public static void iniciar(Usuario usuario) { actual = usuario; }

    public static void cerrar() { actual = null; }

    public static Usuario actual() {
        if (actual == null) throw new IllegalStateException("No hay sesión iniciada");
        return actual;
    }

    public static boolean haySesion() { return actual != null; }
}
