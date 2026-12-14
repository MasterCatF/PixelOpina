package pe.edu.uni.pixelopina.dao.sqlserver;

import pe.edu.uni.pixelopina.config.ConexionBD;
import pe.edu.uni.pixelopina.dao.DAOException;
import pe.edu.uni.pixelopina.dao.JuegoDAO;
import pe.edu.uni.pixelopina.modelo.ClasificacionEdad;
import pe.edu.uni.pixelopina.modelo.Genero;
import pe.edu.uni.pixelopina.modelo.Juego;

import java.sql.*;
import java.sql.Date;
import java.time.LocalDate;
import java.util.*;

public class JuegoDAOSqlServer implements JuegoDAO {

    private static final String SELECT =
            "SELECT j.id_juego, j.titulo, j.descripcion, j.desarrollador, j.fecha_lanzamiento, j.portada, "
            + "c.id_clasificacion, c.edad_minima FROM JUEGO j "
            + "JOIN CLASIFICACION_EDAD c ON c.id_clasificacion = j.id_clasificacion ";

    private final ConexionBD bd;

    public JuegoDAOSqlServer(ConexionBD bd) { this.bd = bd; }

    @Override
    public List<Juego> listar() {
        try (Connection c = bd.obtener()) {
            Map<Integer, List<Genero>> generos = generosPorJuego(c);
            List<Juego> lista = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(SELECT + "ORDER BY j.titulo");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs, generos));
            }
            return lista;
        } catch (SQLException e) {
            throw new DAOException("Error al listar juegos", e);
        }
    }

    @Override
    public Optional<Juego> buscarPorId(int idJuego) {
        try (Connection c = bd.obtener(); PreparedStatement ps = c.prepareStatement(SELECT + "WHERE j.id_juego = ?")) {
            ps.setInt(1, idJuego);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs, generosPorJuego(c))) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DAOException("Error al buscar juego", e);
        }
    }

    @Override
    public Juego insertar(Juego j) {
        String sql = "INSERT INTO JUEGO (id_clasificacion, titulo, descripcion, desarrollador, fecha_lanzamiento, portada) "
                + "OUTPUT INSERTED.id_juego VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = bd.obtener()) {
            c.setAutoCommit(false);
            try {
                int id;
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    llenar(ps, j);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        id = rs.getInt(1);
                    }
                }
                guardarGeneros(c, id, j.generos());
                c.commit();
                return j.conId(id);
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DAOException("Error al registrar juego", e);
        }
    }

    @Override
    public void actualizar(Juego j) {
        String sql = "UPDATE JUEGO SET id_clasificacion = ?, titulo = ?, descripcion = ?, desarrollador = ?, "
                + "fecha_lanzamiento = ?, portada = ? WHERE id_juego = ?";
        try (Connection c = bd.obtener()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    llenar(ps, j);
                    ps.setInt(7, j.id());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM JUEGO_GENERO WHERE id_juego = ?")) {
                    ps.setInt(1, j.id());
                    ps.executeUpdate();
                }
                guardarGeneros(c, j.id(), j.generos());
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DAOException("Error al actualizar juego", e);
        }
    }

    @Override
    public void eliminar(int idJuego) {
        try (Connection c = bd.obtener(); PreparedStatement ps = c.prepareStatement("DELETE FROM JUEGO WHERE id_juego = ?")) {
            ps.setInt(1, idJuego);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Error al eliminar juego", e);
        }
    }

    private static void llenar(PreparedStatement ps, Juego j) throws SQLException {
        ps.setInt(1, j.clasificacion().id());
        ps.setString(2, j.titulo());
        ps.setString(3, j.descripcion());
        ps.setString(4, j.desarrollador());
        ps.setDate(5, j.fechaLanzamiento() == null ? null : Date.valueOf(j.fechaLanzamiento()));
        ps.setString(6, j.portada());
    }

    private static void guardarGeneros(Connection c, int idJuego, List<Genero> generos) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO JUEGO_GENERO (id_juego, id_genero) VALUES (?, ?)")) {
            for (Genero g : generos) {
                ps.setInt(1, idJuego);
                ps.setInt(2, g.id());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static Map<Integer, List<Genero>> generosPorJuego(Connection c) throws SQLException {
        Map<Integer, List<Genero>> mapa = new HashMap<>();
        String sql = "SELECT jg.id_juego, g.id_genero, g.nombre FROM JUEGO_GENERO jg "
                + "JOIN GENERO g ON g.id_genero = jg.id_genero ORDER BY g.nombre";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                mapa.computeIfAbsent(rs.getInt(1), k -> new ArrayList<>()).add(new Genero(rs.getInt(2), rs.getString(3)));
            }
        }
        return mapa;
    }

    private static Juego mapear(ResultSet rs, Map<Integer, List<Genero>> generos) throws SQLException {
        int id = rs.getInt("id_juego");
        Date f = rs.getDate("fecha_lanzamiento");
        LocalDate fecha = f == null ? null : f.toLocalDate();
        return new Juego(id, rs.getString("titulo"), rs.getString("descripcion"), rs.getString("desarrollador"),
                fecha, rs.getString("portada"),
                new ClasificacionEdad(rs.getInt("id_clasificacion"), rs.getInt("edad_minima")),
                generos.getOrDefault(id, List.of()));
    }
}
