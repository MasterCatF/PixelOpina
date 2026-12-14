package pe.edu.uni.pixelopina.servicio;

/** Error de regla de negocio con un mensaje listo para mostrar al usuario. */
public class ServicioException extends RuntimeException {
    public ServicioException(String mensaje) {
        super(mensaje);
    }
}
