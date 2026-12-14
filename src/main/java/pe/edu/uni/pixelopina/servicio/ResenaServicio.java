package pe.edu.uni.pixelopina.servicio;

import pe.edu.uni.pixelopina.dao.ComentarioDAO;
import pe.edu.uni.pixelopina.dao.ResenaDAO;
import pe.edu.uni.pixelopina.modelo.*;
import pe.edu.uni.pixelopina.seguridad.SesionUsuario;

import java.util.List;
import java.util.Optional;

/** Reglas de negocio de reseñas y comentarios. */
public class ResenaServicio {

    private final ResenaDAO resenaDAO;
    private final ComentarioDAO comentarioDAO;
    private final AnalizadorSentimiento analizador = new AnalizadorSentimiento();
    private final FiltroLenguaje filtro = new FiltroLenguaje();

    public ResenaServicio(ResenaDAO resenaDAO, ComentarioDAO comentarioDAO) {
        this.resenaDAO = resenaDAO;
        this.comentarioDAO = comentarioDAO;
    }

    public List<Resena> deJuego(int idJuego) { return resenaDAO.listarPorJuego(idJuego); }

    public List<Resena> deUsuario(int idUsuario) { return resenaDAO.listarPorUsuario(idUsuario); }

    public List<Resena> todas() { return resenaDAO.listarTodas(); }

    public Optional<Resena> miResena(int idJuego) {
        return resenaDAO.buscarPorUsuarioYJuego(SesionUsuario.actual().id(), idJuego);
    }

    public AnalizadorSentimiento.Resultado analizar(String texto) { return analizador.analizar(texto); }

    /** Crea o actualiza la reseña del usuario actual (una por juego). */
    public Resena publicar(Juego juego, int estrellas, String titulo, String texto) {
        Usuario u = SesionUsuario.actual();
        Validador.calificacion(estrellas);
        Validador.texto(titulo, "El título", 3, 100);
        Validador.texto(texto, "La reseña", 10, 2000);
        filtro.validar(titulo + " " + texto);
        if (juego.clasificacion().edadMinima() > u.edadMaximaPermitida()) {
            throw new ServicioException("Este juego no corresponde a tu rango de edad.");
        }
        Sentimiento s = analizador.analizar(titulo + ". " + texto).sentimiento();
        Optional<Resena> existente = resenaDAO.buscarPorUsuarioYJuego(u.id(), juego.id());
        Resena r = new Resena(existente.map(Resena::id).orElse(0), u.id(), u.nombreUsuario(), juego.id(),
                juego.titulo(), estrellas, titulo.strip(), texto.strip(), null, s);
        if (existente.isPresent()) {
            resenaDAO.actualizar(r);
            return r;
        }
        return resenaDAO.insertar(r);
    }

    /** El autor o un administrador pueden eliminar una reseña. */
    public void eliminar(Resena r) {
        Usuario u = SesionUsuario.actual();
        if (r.idUsuario() != u.id() && !u.esAdmin()) {
            throw new ServicioException("Solo puedes eliminar tus propias reseñas.");
        }
        resenaDAO.eliminar(r.id());
    }

    public List<Comentario> comentarios(int idResena) { return comentarioDAO.listarPorResena(idResena); }

    public List<Comentario> todosLosComentarios() { return comentarioDAO.listarTodos(); }

    public Comentario comentar(Resena resena, String texto) {
        Usuario u = SesionUsuario.actual();
        Validador.texto(texto, "El comentario", 2, 500);
        filtro.validar(texto);
        return comentarioDAO.insertar(new Comentario(0, resena.id(), u.id(), u.nombreUsuario(), texto.strip(), null));
    }

    public void eliminarComentario(Comentario c) {
        Usuario u = SesionUsuario.actual();
        if (c.idUsuario() != u.id() && !u.esAdmin()) {
            throw new ServicioException("Solo puedes eliminar tus propios comentarios.");
        }
        comentarioDAO.eliminar(c.id());
    }
}
