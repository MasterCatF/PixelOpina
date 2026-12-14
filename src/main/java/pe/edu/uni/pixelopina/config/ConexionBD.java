package pe.edu.uni.pixelopina.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.InputStream;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Pool de conexiones a SQL Server con HikariCP.
 * Lee db.properties desde la carpeta de trabajo o desde el classpath
 * (ver src/main/resources/db.properties.ejemplo).
 */
public final class ConexionBD implements AutoCloseable {

    private static final Logger LOG = Logger.getLogger(ConexionBD.class.getName());

    private final HikariDataSource dataSource;
    private final String descripcion;

    private ConexionBD(Properties p) {
        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl(p.getProperty("db.url"));
        cfg.setUsername(p.getProperty("db.usuario"));
        cfg.setPassword(p.getProperty("db.clave"));
        cfg.setMaximumPoolSize(Integer.parseInt(p.getProperty("db.pool.max", "5")));
        cfg.setConnectionTimeout(Long.parseLong(p.getProperty("db.timeout.ms", "3000")));
        cfg.setInitializationFailTimeout(1);
        cfg.setPoolName("PixelOpinaPool");
        this.dataSource = new HikariDataSource(cfg);
        String url = p.getProperty("db.url", "");
        int inicio = url.indexOf("//");
        int fin = url.indexOf(';');
        this.descripcion = inicio >= 0 && fin > inicio ? url.substring(inicio + 2, fin) : url;
    }

    /** Devuelve una conexión lista o null si no hay configuración o el servidor no responde. */
    public static ConexionBD intentarConectar() {
        Properties p = cargarPropiedades();
        if (p == null || "demo".equalsIgnoreCase(p.getProperty("db.modo"))) {
            return null;
        }
        try {
            ConexionBD c = new ConexionBD(p);
            try (Connection ignored = c.obtener()) {
                return c;
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudo conectar a SQL Server, se usará el modo demo: {0}", e.getMessage());
            return null;
        }
    }

    private static Properties cargarPropiedades() {
        Properties p = new Properties();
        try {
            Path local = Path.of("db.properties");
            if (Files.exists(local)) {
                try (Reader r = Files.newBufferedReader(local)) {
                    p.load(r);
                    return p;
                }
            }
            try (InputStream in = ConexionBD.class.getResourceAsStream("/db.properties")) {
                if (in == null) return null;
                p.load(in);
                return p;
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudo leer db.properties", e);
            return null;
        }
    }

    public Connection obtener() throws SQLException {
        return dataSource.getConnection();
    }

    public String getDescripcion() { return descripcion; }

    @Override
    public void close() {
        dataSource.close();
    }
}
