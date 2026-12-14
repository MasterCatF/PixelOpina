package pe.edu.uni.pixelopina;

/**
 * Punto de entrada para el JAR ejecutable: evita el error
 * "JavaFX runtime components are missing" cuando la clase principal extiende Application.
 */
public final class Launcher {
    public static void main(String[] args) {
        PixelOpinaApp.main(args);
    }
}
