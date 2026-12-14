package pe.edu.uni.pixelopina.servicio;

import pe.edu.uni.pixelopina.dao.UsuarioDAO;
import pe.edu.uni.pixelopina.modelo.RangoEdad;
import pe.edu.uni.pixelopina.modelo.Rol;
import pe.edu.uni.pixelopina.modelo.Usuario;
import pe.edu.uni.pixelopina.seguridad.PasswordHasher;
import pe.edu.uni.pixelopina.seguridad.SesionUsuario;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Registro e inicio de sesión, con bloqueo temporal tras 5 intentos fallidos. */
public class AuthServicio {

    static final int MAX_INTENTOS = 5;
    static final long BLOQUEO_MS = 60_000;

    private final UsuarioDAO usuarioDAO;
    private final Map<String, int[]> intentos = new HashMap<>();
    private final Map<String, Long> bloqueadoHasta = new HashMap<>();

    public AuthServicio(UsuarioDAO usuarioDAO) { this.usuarioDAO = usuarioDAO; }

    public Usuario iniciarSesion(String usuarioOCorreo, char[] clave) {
        try {
            if (usuarioOCorreo == null || usuarioOCorreo.isBlank() || clave == null || clave.length == 0) {
                throw new ServicioException("Ingresa tu usuario y contraseña.");
            }
            String clavePersona = usuarioOCorreo.strip().toLowerCase();
            Long hasta = bloqueadoHasta.get(clavePersona);
            if (hasta != null && hasta > System.currentTimeMillis()) {
                long seg = (hasta - System.currentTimeMillis()) / 1000 + 1;
                throw new ServicioException("Demasiados intentos. Intenta de nuevo en " + seg + " s.");
            }
            Optional<Usuario> encontrado = usuarioOCorreo.contains("@")
                    ? usuarioDAO.buscarPorCorreo(usuarioOCorreo.strip())
                    : usuarioDAO.buscarPorNombre(usuarioOCorreo.strip());
            // Mensaje genérico: no revela si el usuario existe.
            if (encontrado.isEmpty() || !PasswordHasher.verificar(clave, encontrado.get().salt(), encontrado.get().hash())) {
                registrarFallo(clavePersona);
                throw new ServicioException("Usuario o contraseña incorrectos.");
            }
            Usuario u = encontrado.get();
            if (!u.activo()) {
                throw new ServicioException("Tu cuenta está suspendida. Contacta al administrador.");
            }
            intentos.remove(clavePersona);
            bloqueadoHasta.remove(clavePersona);
            SesionUsuario.iniciar(u);
            return u;
        } finally {
            if (clave != null) Arrays.fill(clave, '\0');
        }
    }

    private void registrarFallo(String clavePersona) {
        int[] n = intentos.computeIfAbsent(clavePersona, k -> new int[1]);
        if (++n[0] >= MAX_INTENTOS) {
            bloqueadoHasta.put(clavePersona, System.currentTimeMillis() + BLOQUEO_MS);
            intentos.remove(clavePersona);
        }
    }

    public Usuario registrar(String nombreUsuario, String correo, char[] clave, char[] confirmacion, RangoEdad rango) {
        try {
            Validador.nombreUsuario(nombreUsuario);
            Validador.correo(correo);
            Validador.clave(clave);
            if (!Arrays.equals(clave, confirmacion)) {
                throw new ServicioException("Las contraseñas no coinciden.");
            }
            if (rango == null) {
                throw new ServicioException("Selecciona tu rango de edad.");
            }
            if (usuarioDAO.buscarPorNombre(nombreUsuario).isPresent()) {
                throw new ServicioException("Ese nombre de usuario ya está en uso.");
            }
            if (usuarioDAO.buscarPorCorreo(correo).isPresent()) {
                throw new ServicioException("Ese correo ya está registrado.");
            }
            String sal = PasswordHasher.generarSal();
            Usuario nuevo = new Usuario(0, nombreUsuario, correo.toLowerCase(), PasswordHasher.hash(clave, sal), sal,
                    Rol.USUARIO, rango, true, null);
            return usuarioDAO.insertar(nuevo);
        } finally {
            if (clave != null) Arrays.fill(clave, '\0');
            if (confirmacion != null) Arrays.fill(confirmacion, '\0');
        }
    }

    public void cerrarSesion() {
        SesionUsuario.cerrar();
    }
}
