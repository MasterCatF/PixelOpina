package pe.edu.uni.pixelopina.dao.sqlserver;

import pe.edu.uni.pixelopina.config.ConexionBD;
import pe.edu.uni.pixelopina.dao.ComentarioDAO;
import pe.edu.uni.pixelopina.dao.DAOException;
import pe.edu.uni.pixelopina.modelo.Comentario;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ComentarioDAOSqlServer implements ComentarioDAO {

    private static final String SELECT =
            "SELECT c.id_comentario, c.id_resena, c.id_usuario, u.nombre_usuario, c.texto, c.fecha "
            + "FROM COMENTARIO c JOIN USUARIO u ON u.id_usuario = c.id_usuario ";

    private final ConexionBD bd;

    public ComentarioDAOSqlServer(ConexionBD bd) { this.bd = bd; }

    @Override
    public List<Comentario> listarTodos() {
        return listar(SELECT + "ORDER BY c.fecha DESC");
    }

    @Override
    public List<Comentario> listarPorResena(int idResena) {
        return listar(SELECT + "WHERE c.id_resena = ? ORDER BY c.fecha", idResena);
    }

    @Override
    public Comentario insertar(Comentario co) {
        String sql = "INSERT INTO COMENTARIO (id_resena, id_usuario, texto) OUTPUT INSERTED.id_comentario VALUES (?, ?, ?)";
        try (Connection c = bd.obtener(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, co.idResena());
            ps.setInt(2, co.idUsuario());
            ps.setString(3, co.texto());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return co.conId(rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new DAOException("Error al registrar comentario", e);
        }
    }

    @Override
    public void eliminar(int idComentario) {
        try (Connection c = bd.obtener();
             PreparedStatement ps = c.prepareStatement("DELETE FROM COMENTARIO WHERE id_comentario = ?")) {
            ps.setInt(1, idComentario);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Error al eliminar comentario", e);
        }
    }

    private List<Comentario> listar(String sql, Object... params) {
        List<Comentario> lista = new ArrayList<>();
        try (Connection c = bd.obtener(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Comentario(rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getString(4),
                            rs.getString(5), rs.getTimestamp(6).toLocalDateTime()));
                }
            }
            return lista;
        } catch (SQLException e) {
            throw new DAOException("Error al consultar comentarios", e);
        }
    }
}
