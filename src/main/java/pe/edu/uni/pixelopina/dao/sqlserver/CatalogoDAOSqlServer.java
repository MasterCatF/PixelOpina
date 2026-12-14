package pe.edu.uni.pixelopina.dao.sqlserver;

import pe.edu.uni.pixelopina.config.ConexionBD;
import pe.edu.uni.pixelopina.dao.CatalogoDAO;
import pe.edu.uni.pixelopina.dao.DAOException;
import pe.edu.uni.pixelopina.modelo.ClasificacionEdad;
import pe.edu.uni.pixelopina.modelo.Genero;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CatalogoDAOSqlServer implements CatalogoDAO {

    private final ConexionBD bd;

    public CatalogoDAOSqlServer(ConexionBD bd) { this.bd = bd; }

    @Override
    public List<Genero> listarGeneros() {
        List<Genero> lista = new ArrayList<>();
        try (Connection c = bd.obtener();
             PreparedStatement ps = c.prepareStatement("SELECT id_genero, nombre FROM GENERO ORDER BY nombre");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(new Genero(rs.getInt(1), rs.getString(2)));
            return lista;
        } catch (SQLException e) {
            throw new DAOException("Error al listar géneros", e);
        }
    }

    @Override
    public List<ClasificacionEdad> listarClasificaciones() {
        List<ClasificacionEdad> lista = new ArrayList<>();
        try (Connection c = bd.obtener();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id_clasificacion, edad_minima FROM CLASIFICACION_EDAD ORDER BY edad_minima");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(new ClasificacionEdad(rs.getInt(1), rs.getInt(2)));
            return lista;
        } catch (SQLException e) {
            throw new DAOException("Error al listar clasificaciones", e);
        }
    }
}
