package pe.edu.uni.pixelopina.dao.memoria;

import pe.edu.uni.pixelopina.dao.*;
import pe.edu.uni.pixelopina.modelo.*;
import pe.edu.uni.pixelopina.seguridad.PasswordHasher;
import pe.edu.uni.pixelopina.servicio.AnalizadorSentimiento;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Implementación en memoria de todos los DAO (modo demo y pruebas).
 * Replica las reglas de la base: unicidad de usuario/correo, una reseña por usuario y juego,
 * y borrado en cascada de reseñas y comentarios.
 */
public class BaseDatosMemoria {

    private final List<Usuario> usuarios = new ArrayList<>();
    private final List<Genero> generos = new ArrayList<>();
    private final List<ClasificacionEdad> clasificaciones = new ArrayList<>();
    private final List<Juego> juegos = new ArrayList<>();
    private final List<Resena> resenas = new ArrayList<>();
    private final List<Comentario> comentarios = new ArrayList<>();
    private final AtomicInteger secUsuario = new AtomicInteger();
    private final AtomicInteger secJuego = new AtomicInteger();
    private final AtomicInteger secResena = new AtomicInteger();
    private final AtomicInteger secComentario = new AtomicInteger();

    public BaseDatosMemoria() {
        this(true);
    }

    public BaseDatosMemoria(boolean cargarSemilla) {
        for (int i = 0; i < DatosSemilla.CLASIFICACIONES.length; i++) {
            clasificaciones.add(new ClasificacionEdad(i + 1, DatosSemilla.CLASIFICACIONES[i]));
        }
        for (int i = 0; i < DatosSemilla.GENEROS.length; i++) {
            generos.add(new Genero(i + 1, DatosSemilla.GENEROS[i]));
        }
        if (cargarSemilla) cargarSemilla();
    }

    private void cargarSemilla() {
        LocalDateTime base = LocalDateTime.now().minusDays(60);
        for (String[] u : DatosSemilla.USUARIOS) {
            String sal = PasswordHasher.generarSal();
            usuarios.add(new Usuario(secUsuario.incrementAndGet(), u[0], u[1],
                    PasswordHasher.hash(u[2].toCharArray(), sal), sal, Rol.valueOf(u[3]),
                    RangoEdad.desdeCodigoBD(u[4]), true, base));
        }
        for (String[] j : DatosSemilla.JUEGOS) {
            List<Genero> gs = Arrays.stream(j[5].split(",")).map(s -> generos.get(Integer.parseInt(s) - 1)).toList();
            juegos.add(new Juego(secJuego.incrementAndGet(), j[0], j[1], j[2], LocalDate.parse(j[3]), null,
                    clasificaciones.get(Integer.parseInt(j[4]) - 1), gs));
        }
        AnalizadorSentimiento analizador = new AnalizadorSentimiento();
        int dia = 0;
        for (Object[] r : DatosSemilla.RESENAS) {
            Usuario u = usuarios.get((int) r[0] - 1);
            Juego j = juegos.get((int) r[1] - 1);
            String texto = (String) r[4];
            resenas.add(new Resena(secResena.incrementAndGet(), u.id(), u.nombreUsuario(), j.id(), j.titulo(),
                    (int) r[2], (String) r[3], texto, base.plusDays(dia += 2).plusHours(dia),
                    analizador.analizar(texto).sentimiento()));
        }
        for (Object[] c : DatosSemilla.COMENTARIOS) {
            Usuario u = usuarios.get((int) c[1] - 1);
            comentarios.add(new Comentario(secComentario.incrementAndGet(), (int) c[0], u.id(), u.nombreUsuario(),
                    (String) c[2], base.plusDays(45).plusHours(comentarios.size())));
        }
    }

    public UsuarioDAO usuarios() {
        return new UsuarioDAO() {
            @Override public synchronized Optional<Usuario> buscarPorNombre(String n) {
                return usuarios.stream().filter(u -> u.nombreUsuario().equalsIgnoreCase(n)).findFirst();
            }
            @Override public synchronized Optional<Usuario> buscarPorCorreo(String c) {
                return usuarios.stream().filter(u -> u.correo().equalsIgnoreCase(c)).findFirst();
            }
            @Override public synchronized Usuario insertar(Usuario u) {
                if (buscarPorNombre(u.nombreUsuario()).isPresent() || buscarPorCorreo(u.correo()).isPresent()) {
                    throw new DAOException("Violación de UNIQUE en USUARIO", null);
                }
                Usuario nuevo = new Usuario(secUsuario.incrementAndGet(), u.nombreUsuario(), u.correo(), u.hash(),
                        u.salt(), u.rol(), u.rangoEdad(), true, LocalDateTime.now());
                usuarios.add(nuevo);
                return nuevo;
            }
            @Override public synchronized List<Usuario> listar() {
                return usuarios.stream().sorted(Comparator.comparing(Usuario::nombreUsuario)).toList();
            }
            @Override public synchronized void actualizarRol(int id, Rol rol) {
                usuarios.replaceAll(u -> u.id() == id ? u.conRol(rol) : u);
            }
            @Override public synchronized void actualizarActivo(int id, boolean activo) {
                usuarios.replaceAll(u -> u.id() == id ? u.conActivo(activo) : u);
            }
        };
    }

    public CatalogoDAO catalogo() {
        return new CatalogoDAO() {
            @Override public List<Genero> listarGeneros() {
                return generos.stream().sorted(Comparator.comparing(Genero::nombre)).toList();
            }
            @Override public List<ClasificacionEdad> listarClasificaciones() {
                return List.copyOf(clasificaciones);
            }
        };
    }

    public JuegoDAO juegos() {
        return new JuegoDAO() {
            @Override public synchronized List<Juego> listar() {
                return juegos.stream().sorted(Comparator.comparing(Juego::titulo)).toList();
            }
            @Override public synchronized Optional<Juego> buscarPorId(int id) {
                return juegos.stream().filter(j -> j.id() == id).findFirst();
            }
            @Override public synchronized Juego insertar(Juego j) {
                Juego nuevo = j.conId(secJuego.incrementAndGet());
                juegos.add(nuevo);
                return nuevo;
            }
            @Override public synchronized void actualizar(Juego j) {
                juegos.replaceAll(x -> x.id() == j.id() ? j : x);
            }
            @Override public synchronized void eliminar(int id) {
                juegos.removeIf(j -> j.id() == id);
                List<Integer> borradas = resenas.stream().filter(r -> r.idJuego() == id).map(Resena::id).toList();
                resenas.removeIf(r -> r.idJuego() == id);
                comentarios.removeIf(c -> borradas.contains(c.idResena()));
            }
        };
    }

    public ResenaDAO resenas() {
        return new ResenaDAO() {
            @Override public synchronized List<Resena> listarTodas() {
                return resenas.stream().sorted(Comparator.comparing(Resena::fecha).reversed()).toList();
            }
            @Override public synchronized List<Resena> listarPorJuego(int idJuego) {
                return listarTodas().stream().filter(r -> r.idJuego() == idJuego).toList();
            }
            @Override public synchronized List<Resena> listarPorUsuario(int idUsuario) {
                return listarTodas().stream().filter(r -> r.idUsuario() == idUsuario).toList();
            }
            @Override public synchronized Optional<Resena> buscarPorUsuarioYJuego(int idUsuario, int idJuego) {
                return resenas.stream().filter(r -> r.idUsuario() == idUsuario && r.idJuego() == idJuego).findFirst();
            }
            @Override public synchronized Resena insertar(Resena r) {
                if (buscarPorUsuarioYJuego(r.idUsuario(), r.idJuego()).isPresent()) {
                    throw new DAOException("Violación de UQ_RESENA_USUARIO_JUEGO", null);
                }
                Resena nueva = new Resena(secResena.incrementAndGet(), r.idUsuario(), r.nombreUsuario(), r.idJuego(),
                        r.tituloJuego(), r.calificacion(), r.titulo(), r.texto(), LocalDateTime.now(), r.sentimiento());
                resenas.add(nueva);
                return nueva;
            }
            @Override public synchronized void actualizar(Resena r) {
                resenas.replaceAll(x -> x.id() == r.id()
                        ? new Resena(r.id(), x.idUsuario(), x.nombreUsuario(), x.idJuego(), x.tituloJuego(),
                        r.calificacion(), r.titulo(), r.texto(), LocalDateTime.now(), r.sentimiento())
                        : x);
            }
            @Override public synchronized void eliminar(int id) {
                resenas.removeIf(r -> r.id() == id);
                comentarios.removeIf(c -> c.idResena() == id);
            }
        };
    }

    public ComentarioDAO comentarios() {
        return new ComentarioDAO() {
            @Override public synchronized List<Comentario> listarTodos() {
                return comentarios.stream().sorted(Comparator.comparing(Comentario::fecha).reversed()).toList();
            }
            @Override public synchronized List<Comentario> listarPorResena(int idResena) {
                return comentarios.stream().filter(c -> c.idResena() == idResena)
                        .sorted(Comparator.comparing(Comentario::fecha)).toList();
            }
            @Override public synchronized Comentario insertar(Comentario c) {
                Comentario nuevo = new Comentario(secComentario.incrementAndGet(), c.idResena(), c.idUsuario(),
                        c.nombreUsuario(), c.texto(), LocalDateTime.now());
                comentarios.add(nuevo);
                return nuevo;
            }
            @Override public synchronized void eliminar(int id) {
                comentarios.removeIf(c -> c.id() == id);
            }
        };
    }
}
