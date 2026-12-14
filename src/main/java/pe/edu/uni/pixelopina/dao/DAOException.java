package pe.edu.uni.pixelopina.dao;

/** Error de acceso a datos (envuelve SQLException para no acoplar las capas superiores a JDBC). */
public class DAOException extends RuntimeException {
    public DAOException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
