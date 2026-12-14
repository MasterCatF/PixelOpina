package pe.edu.uni.pixelopina.servicio;

import pe.edu.uni.pixelopina.dao.FabricaDAO;

/** Punto único de acceso a los servicios (los controladores no conocen los DAO). */
public final class Servicios {

    private static Servicios instancia;

    private final AuthServicio auth;
    private final JuegoServicio juegos;
    private final ResenaServicio resenas;
    private final RecomendacionServicio recomendaciones = new RecomendacionServicio();
    private final EstadisticaServicio estadisticas = new EstadisticaServicio();
    private final ReporteServicio reportes = new ReporteServicio();
    private final FabricaDAO fabrica;

    private Servicios() {
        fabrica = FabricaDAO.get();
        auth = new AuthServicio(fabrica.usuarios());
        juegos = new JuegoServicio(fabrica.juegos(), fabrica.resenas(), fabrica.catalogo());
        resenas = new ResenaServicio(fabrica.resenas(), fabrica.comentarios());
    }

    public static synchronized Servicios get() {
        if (instancia == null) instancia = new Servicios();
        return instancia;
    }

    public AuthServicio auth() { return auth; }
    public JuegoServicio juegos() { return juegos; }
    public ResenaServicio resenas() { return resenas; }
    public RecomendacionServicio recomendaciones() { return recomendaciones; }
    public EstadisticaServicio estadisticas() { return estadisticas; }
    public ReporteServicio reportes() { return reportes; }
    public AdminServicio admin() { return new AdminServicio(fabrica.usuarios()); }
    public boolean modoDemo() { return fabrica.isModoDemo(); }
    public String origenDatos() { return fabrica.getDescripcionOrigen(); }
}
