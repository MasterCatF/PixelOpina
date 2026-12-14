package pe.edu.uni.pixelopina.dao.sqlserver;

import pe.edu.uni.pixelopina.config.ConexionBD;
import pe.edu.uni.pixelopina.dao.DAOException;
import pe.edu.uni.pixelopina.dao.UsuarioDAO;
import pe.edu.uni.pixelopina.modelo.RangoEdad;
import pe.edu.uni.pixelopina.modelo.Rol;
import pe.edu.uni.pixelopina.modelo.Usuario;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UsuarioDAOSqlServer implements UsuarioDAO {

    private static final String COLUMNAS =
            "id_usuario, nombre_usuario, correo, hash, salt, rol, rango_edad, activo, fecha_registro";

    private final ConexionBD bd;

    public UsuarioDAOSqlServer(ConexionBD bd) { this.bd = bd; }

    @Override
    public Optional<Usuario> buscarPorNombre(String nombreUsuario) {
        return buscarUno("SELECT " + COLUMNAS + " FROM USUARIO WHERE nombre_usuario = ?", nombreUsuario);
    }

    @Override
    public Optional<Usuario> buscarPorCorreo(String correo) {
        return buscarUno("SELECT " + COLUMNAS + " FROM USUARIO WHERE correo = ?", correo);
    }

    private Optional<Usuario> buscarUno(String sql, String valor) {
        try (Connection c = bd.obtener(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, valor);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DAOException("Error al buscar usuario", e);
        }
    }

    @Override
    public Usuario insertar(Usuario u) {
        String sql = "INSERT INTO USUARIO (nombre_usuario, correo, hash, salt, rol, rango_edad) "
                + "OUTPUT INSERTED.id_usuario VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = bd.obtener(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, u.nombreUsuario());
            ps.setString(2, u.correo());
            ps.setString(3, u.hash());
            ps.setString(4, u.salt());
            ps.setString(5, u.rol().name());
            ps.setString(6, u.rangoEdad() == null ? null : u.rangoEdad().codigoBD());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return u.conId(rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al registrar usuario", e);
        }
    }

    @Override
    public List<Usuario> listar() {
        List<Usuario> lista = new ArrayList<>();
        try (Connection c = bd.obtener();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNAS + " FROM USUARIO ORDER BY nombre_usuario");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
            return lista;
        } catch (SQLException e) {
            throw new DAOException("Error al listar usuarios", e);
        }
    }

    @Override
    public void actualizarRol(int idUsuario, Rol rol) {
        ejecutar("UPDATE USUARIO SET rol = ? WHERE id_usuario = ?", rol.name(), idUsuario);
    }

    @Override
    public void actualizarActivo(int idUsuario, boolean activo) {
        ejecutar("UPDATE USUARIO SET activo = ? WHERE id_usuario = ?", activo, idUsuario);
    }

    private void ejecutar(String sql, Object valor, int id) {
        try (Connection c = bd.obtener(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, valor);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Error al actualizar usuario", e);
        }
    }

    private static Usuario mapear(ResultSet rs) throws SQLException {
        Timestamp f = rs.getTimestamp("fecha_registro");
        return new Usuario(
                rs.getInt("id_usuario"),
                rs.getString("nombre_usuario"),
                rs.getString("correo"),
                rs.getString("hash"),
                rs.getString("salt"),
                Rol.valueOf(rs.getString("rol")),
                RangoEdad.desdeCodigoBD(rs.getString("rango_edad")),
                rs.getBoolean("activo"),
                f == null ? null : f.toLocalDateTime());
    }
}
