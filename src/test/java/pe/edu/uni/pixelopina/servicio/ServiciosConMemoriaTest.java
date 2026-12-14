package pe.edu.uni.pixelopina.servicio;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pe.edu.uni.pixelopina.dao.memoria.BaseDatosMemoria;
import pe.edu.uni.pixelopina.modelo.*;
import pe.edu.uni.pixelopina.seguridad.SesionUsuario;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas de integración de los servicios sobre la base en memoria (sin SQL Server). */
class ServiciosConMemoriaTest {

    private BaseDatosMemoria bd;
    private AuthServicio auth;
    private JuegoServicio juegos;
    private ResenaServicio resenas;

    @BeforeEach
    void preparar() {
        bd = new BaseDatosMemoria();
        auth = new AuthServicio(bd.usuarios());
        juegos = new JuegoServicio(bd.juegos(), bd.resenas(), bd.catalogo());
        resenas = new ResenaServicio(bd.resenas(), bd.comentarios());
    }

    @AfterEach
    void limpiar() {
        SesionUsuario.cerrar();
    }

    @Test
    void loginCorrectoIniciaSesion() {
        Usuario u = auth.iniciarSesion("admin", "Admin12345".toCharArray());
        assertTrue(u.esAdmin());
        assertTrue(SesionUsuario.haySesion());
    }

    @Test
    void loginPorCorreoTambienFunciona() {
        assertEquals("ana_gamer", auth.iniciarSesion("ana@pixelopina.test", "Prueba12345".toCharArray()).nombreUsuario());
    }

    @Test
    void claveIncorrectaDaMensajeGenerico() {
        ServicioException e = assertThrows(ServicioException.class,
                () -> auth.iniciarSesion("admin", "otra".toCharArray()));
        assertEquals("Usuario o contraseña incorrectos.", e.getMessage());
    }

    @Test
    void bloqueaTrasCincoIntentosFallidos() {
        for (int i = 0; i < AuthServicio.MAX_INTENTOS; i++) {
            assertThrows(ServicioException.class, () -> auth.iniciarSesion("luis_pro", "mal".toCharArray()));
        }
        ServicioException e = assertThrows(ServicioException.class,
                () -> auth.iniciarSesion("luis_pro", "Prueba12345".toCharArray()));
        assertTrue(e.getMessage().startsWith("Demasiados intentos"));
    }

    @Test
    void registroRechazaUsuarioDuplicado() {
        assertThrows(ServicioException.class, () -> auth.registrar("admin", "otro@x.com",
                "Clave1234".toCharArray(), "Clave1234".toCharArray(), RangoEdad.R18_24));
    }

    @Test
    void registroYLoginDeUsuarioNuevo() {
        auth.registrar("nuevo_user", "nuevo@x.com", "Clave1234".toCharArray(), "Clave1234".toCharArray(), RangoEdad.R25_34);
        assertEquals(Rol.USUARIO, auth.iniciarSesion("nuevo_user", "Clave1234".toCharArray()).rol());
    }

    @Test
    void menorDeEdadNoVeJuegosParaAdultos() {
        Usuario kevin = auth.iniciarSesion("kevin13", "Prueba12345".toCharArray());
        assertTrue(juegos.resumenes(kevin).stream()
                .allMatch(r -> r.juego().clasificacion().edadMinima() <= 12));
        assertTrue(juegos.resumenes(null).size() > juegos.resumenes(kevin).size());
    }

    @Test
    void publicarReseñaNuevaYLuegoActualizarla() {
        auth.iniciarSesion("kevin13", "Prueba12345".toCharArray());
        Juego granja = juegos.buscar(null, "Granja", null, null).get(0).juego();
        int antes = resenas.deJuego(granja.id()).size();
        // kevin ya reseñó Granja Feliz en los datos de prueba: se actualiza, no se duplica
        Resena r = resenas.publicar(granja, 2, "Cambié de opinión", "Es aburrido después de un tiempo");
        assertEquals(antes, resenas.deJuego(granja.id()).size());
        assertEquals(Sentimiento.NEGATIVO, r.sentimiento());
    }

    @Test
    void noPermiteReseñarJuegoNoAptoParaLaEdad() {
        auth.iniciarSesion("kevin13", "Prueba12345".toCharArray());
        Juego asedio = juegos.buscar(null, "Asedio", null, null).get(0).juego();
        assertThrows(ServicioException.class, () -> resenas.publicar(asedio, 5, "Genial", "Me encantó este juego"));
    }

    @Test
    void usuarioNoPuedeBorrarReseñaAjena() {
        auth.iniciarSesion("kevin13", "Prueba12345".toCharArray());
        Resena ajena = resenas.todas().stream().filter(r -> r.idUsuario() != SesionUsuario.actual().id()).findFirst().orElseThrow();
        assertThrows(ServicioException.class, () -> resenas.eliminar(ajena));
    }

    @Test
    void eliminarJuegoBorraSusResenasEnCascada() {
        auth.iniciarSesion("admin", "Admin12345".toCharArray());
        Juego reino = juegos.buscar(null, "Reino", null, null).get(0).juego();
        assertFalse(resenas.deJuego(reino.id()).isEmpty());
        juegos.eliminar(reino.id());
        assertTrue(resenas.deJuego(reino.id()).isEmpty());
    }

    @Test
    void soloAdminPuedeGuardarJuegos() {
        auth.iniciarSesion("ana_gamer", "Prueba12345".toCharArray());
        Juego j = new Juego(0, "Test", null, null, null, null, juegos.clasificaciones().get(0), juegos.generos());
        assertThrows(ServicioException.class, () -> juegos.guardar(j));
    }

    @Test
    void puntajeBayesianoPenalizaPocasResenas() {
        Juego a = new Juego(1, "A", null, null, null, null, new ClasificacionEdad(1, 3), List.of());
        Juego b = new Juego(2, "B", null, null, null, null, new ClasificacionEdad(1, 3), List.of());
        List<Resena> rs = new java.util.ArrayList<>();
        rs.add(new Resena(1, 1, "u", 1, "A", 5, "t", "x", null, null));
        // B: 10 reseñas con promedio 4.8
        for (int i = 0; i < 10; i++) rs.add(new Resena(10 + i, 10 + i, "u", 2, "B", i < 8 ? 5 : 4, "t", "x", null, null));
        // C: juego mal valorado que baja el promedio global
        Juego c = new Juego(3, "C", null, null, null, null, new ClasificacionEdad(1, 3), List.of());
        for (int i = 0; i < 10; i++) rs.add(new Resena(30 + i, 30 + i, "u", 3, "C", 2, "t", "x", null, null));
        List<JuegoResumen> res = JuegoServicio.calcularResumenes(List.of(a, b, c), rs);
        assertTrue(res.get(0).promedio() > res.get(1).promedio(), "A tiene mejor promedio simple");
        assertTrue(res.get(1).puntajePonderado() > res.get(0).puntajePonderado(), "pero B gana en puntaje ponderado");
    }

    @Test
    void recomiendaJuegosDelGeneroFavoritoYNoRepiteResenados() {
        Usuario maria = auth.iniciarSesion("maria_rpg", "Prueba12345".toCharArray());
        List<RecomendacionServicio.Recomendacion> recs = new RecomendacionServicio()
                .recomendar(juegos.resumenes(maria), resenas.deUsuario(maria.id()), 5);
        assertFalse(recs.isEmpty());
        List<Integer> resenados = resenas.deUsuario(maria.id()).stream().map(Resena::idJuego).toList();
        assertTrue(recs.stream().noneMatch(r -> resenados.contains(r.resumen().juego().id())));
    }
}
