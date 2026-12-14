package pe.edu.uni.pixelopina.dao;

import pe.edu.uni.pixelopina.modelo.Rol;
import pe.edu.uni.pixelopina.modelo.Usuario;

import java.util.List;
import java.util.Optional;

public interface UsuarioDAO {
    Optional<Usuario> buscarPorNombre(String nombreUsuario);
    Optional<Usuario> buscarPorCorreo(String correo);
    Usuario insertar(Usuario usuario);
    List<Usuario> listar();
    void actualizarRol(int idUsuario, Rol rol);
    void actualizarActivo(int idUsuario, boolean activo);
}
