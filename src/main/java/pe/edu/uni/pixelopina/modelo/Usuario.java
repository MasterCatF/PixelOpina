package pe.edu.uni.pixelopina.modelo;

import java.time.LocalDateTime;

/** Usuario registrado. El hash y la sal nunca se muestran en la interfaz. */
public record Usuario(int id, String nombreUsuario, String correo, String hash, String salt,
                      Rol rol, RangoEdad rangoEdad, boolean activo, LocalDateTime fechaRegistro) {

    public boolean esAdmin() { return rol == Rol.ADMIN; }

    /** Edad máxima de clasificación de juegos permitida para este usuario. */
    public int edadMaximaPermitida() {
        return (esAdmin() || rangoEdad == null) ? 18 : rangoEdad.getEdadMaximaJuego();
    }

    public Usuario conId(int nuevoId) {
        return new Usuario(nuevoId, nombreUsuario, correo, hash, salt, rol, rangoEdad, activo, fechaRegistro);
    }

    public Usuario conRol(Rol nuevoRol) {
        return new Usuario(id, nombreUsuario, correo, hash, salt, nuevoRol, rangoEdad, activo, fechaRegistro);
    }

    public Usuario conActivo(boolean nuevoActivo) {
        return new Usuario(id, nombreUsuario, correo, hash, salt, rol, rangoEdad, nuevoActivo, fechaRegistro);
    }
}
