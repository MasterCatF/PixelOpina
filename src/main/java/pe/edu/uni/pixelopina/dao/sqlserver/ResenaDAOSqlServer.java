package pe.edu.uni.pixelopina.dao.sqlserver;

import pe.edu.uni.pixelopina.config.ConexionBD;
import pe.edu.uni.pixelopina.dao.DAOException;
import pe.edu.uni.pixelopina.dao.ResenaDAO;
import pe.edu.uni.pixelopina.modelo.Resena;
import pe.edu.uni.pixelopina.modelo.Sentimiento;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ResenaDAOSqlServer implements ResenaDAO {

    private static final String SELECT =
            "SELECT r.id_resena, r.id_usuario, u.nombre_usuario, r.id_juego, j.titulo AS titulo_juego, "
            + "r.calificacion, r.titulo, r.texto, r.fecha, r.sentimiento FROM RESENA r "
            + "JOIN USUARIO u ON u.id_usuario = r.id_usuario JOIN JUEGO j ON j.id_juego = r.id_juego ";

    private final ConexionBD bd;

    public ResenaDAOSqlServer(ConexionBD bd) { this.bd = bd; }

    @Override
    public List<Resena> listarTodas() {
        return listar(SELECT + "ORDER BY r.fecha DESC");
    }

    @Override
    public List<Resena> listarPorJuego(int idJuego) {
        return listar(SELECT + "WHERE r.id_juego = ? ORDER BY r.fecha DESC", idJuego);
    }

    @Override
    public List<Resena> listarPorUsuario(int idUsuario) {
        return listar(SELECT + "WHERE r.id_usuario = ? ORDER BY r.fecha DESC", idUsuario);
    }

    @Override
    public Optional<Resena> buscarPorUsuarioYJuego(int idUsuario, int idJuego) {
        return listar(SELECT + "WHERE r.id_usuario = ? AND r.id_juego = ?", idUsuario, idJuego).stream().findFirst();
    }

    @Override
    public Resena insertar(Resena r) {
        String sql = "INSERT INTO RESENA (id_usuario, id_juego, calificacion, titulo, texto, sentimiento) "
                + "OUTPUT INSERTED.id_resena VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = bd.obtener(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, r.idUsuario());
            ps.setInt(2, r.idJuego());
            ps.setInt(3, r.calificacion());
            ps.setString(4, r.titulo());
            ps.setString(5, r.texto());
            ps.setString(6, r.sentimiento() == null ? null : r.sentimiento().name());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return r.conId(rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al registrar reseña", e);
        }
    }

    @Override
    public void actualizar(Resena r) {
        String sql = "UPDATE RESENA SET calificacion = ?, titulo = ?, texto = ?, sentimiento = ?, fecha = SYSDATETIME() "
                + "WHERE id_resena = ?";
        try (Connection c = bd.obtener(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, r.calificacion());
            ps.setString(2, r.titulo());
            ps.setString(3, r.texto());
            ps.setString(4, r.sentimiento() == null ? null : r.sentimiento().name());
            ps.setInt(5, r.id());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Error al actualizar reseña", e);
        }
    }

    @Override
    public void eliminar(int idResena) {
        try (Connection c = bd.obtener(); PreparedStatement ps = c.prepareStatement("DELETE FROM RESENA WHERE id_resena = ?")) {
            ps.setInt(1, idResena);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Error al eliminar reseña", e);
        }
    }

    private List<Resena> listar(String sql, Object... params) {
        List<Resena> lista = new ArrayList<>();
        try (Connection c = bd.obtener(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String s = rs.getString("sentimiento");
                    lista.add(new Resena(rs.getInt("id_resena"), rs.getInt("id_usuario"), rs.getString("nombre_usuario"),
                            rs.getInt("id_juego"), rs.getString("titulo_juego"), rs.getInt("calificacion"),
                            rs.getString("titulo"), rs.getString("texto"), rs.getTimestamp("fecha").toLocalDateTime(),
                            s == null ? null : Sentimiento.valueOf(s)));
                }
            }
            return lista;
        } catch (SQLException e) {
            throw new DAOException("Error al consultar reseñas", e);
        }
    }
}
