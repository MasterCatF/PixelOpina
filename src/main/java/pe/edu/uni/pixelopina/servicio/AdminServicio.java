package pe.edu.uni.pixelopina.servicio;

import pe.edu.uni.pixelopina.dao.UsuarioDAO;
import pe.edu.uni.pixelopina.modelo.Rol;
import pe.edu.uni.pixelopina.modelo.Usuario;
import pe.edu.uni.pixelopina.seguridad.SesionUsuario;

import java.util.List;

/** Gestión de usuarios (solo administradores). */
public class AdminServicio {

    private final UsuarioDAO usuarioDAO;

    public AdminServicio(UsuarioDAO usuarioDAO) { this.usuarioDAO = usuarioDAO; }

    public List<Usuario> usuarios() { return usuarioDAO.listar(); }

    public void cambiarRol(Usuario u, Rol rol) {
        JuegoServicio.exigirAdmin();
        if (u.id() == SesionUsuario.actual().id()) throw new ServicioException("No puedes cambiar tu propio rol.");
        usuarioDAO.actualizarRol(u.id(), rol);
    }

    public void cambiarEstado(Usuario u, boolean activo) {
        JuegoServicio.exigirAdmin();
        if (u.id() == SesionUsuario.actual().id()) throw new ServicioException("No puedes suspender tu propia cuenta.");
        usuarioDAO.actualizarActivo(u.id(), activo);
    }
}
