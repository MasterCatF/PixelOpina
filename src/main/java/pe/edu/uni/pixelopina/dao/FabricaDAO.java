package pe.edu.uni.pixelopina.dao;

import pe.edu.uni.pixelopina.config.ConexionBD;
import pe.edu.uni.pixelopina.dao.memoria.BaseDatosMemoria;
import pe.edu.uni.pixelopina.dao.sqlserver.*;

/**
 * Patrón Abstract Factory: entrega las implementaciones de los DAO.
 * Si SQL Server responde se usa la base real; si no, se activa el modo demo
 * en memoria para que la aplicación pueda mostrarse sin servidor.
 */
public final class FabricaDAO {

    private static FabricaDAO instancia;

    private final UsuarioDAO usuarioDAO;
    private final CatalogoDAO catalogoDAO;
    private final JuegoDAO juegoDAO;
    private final ResenaDAO resenaDAO;
    private final ComentarioDAO comentarioDAO;
    private final boolean modoDemo;
    private final String descripcionOrigen;

    private FabricaDAO() {
        ConexionBD conexion = ConexionBD.intentarConectar();
        if (conexion != null) {
            usuarioDAO = new UsuarioDAOSqlServer(conexion);
            catalogoDAO = new CatalogoDAOSqlServer(conexion);
            juegoDAO = new JuegoDAOSqlServer(conexion);
            resenaDAO = new ResenaDAOSqlServer(conexion);
            comentarioDAO = new ComentarioDAOSqlServer(conexion);
            modoDemo = false;
            descripcionOrigen = "SQL Server · " + conexion.getDescripcion();
        } else {
            BaseDatosMemoria bd = new BaseDatosMemoria();
            usuarioDAO = bd.usuarios();
            catalogoDAO = bd.catalogo();
            juegoDAO = bd.juegos();
            resenaDAO = bd.resenas();
            comentarioDAO = bd.comentarios();
            modoDemo = true;
            descripcionOrigen = "Modo demo (datos en memoria)";
        }
    }

    public static synchronized FabricaDAO get() {
        if (instancia == null) instancia = new FabricaDAO();
        return instancia;
    }

    public UsuarioDAO usuarios() { return usuarioDAO; }
    public CatalogoDAO catalogo() { return catalogoDAO; }
    public JuegoDAO juegos() { return juegoDAO; }
    public ResenaDAO resenas() { return resenaDAO; }
    public ComentarioDAO comentarios() { return comentarioDAO; }
    public boolean isModoDemo() { return modoDemo; }
    public String getDescripcionOrigen() { return descripcionOrigen; }
}
