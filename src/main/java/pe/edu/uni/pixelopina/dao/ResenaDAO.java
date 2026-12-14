package pe.edu.uni.pixelopina.dao;

import pe.edu.uni.pixelopina.modelo.Resena;

import java.util.List;
import java.util.Optional;

public interface ResenaDAO {
    List<Resena> listarTodas();
    List<Resena> listarPorJuego(int idJuego);
    List<Resena> listarPorUsuario(int idUsuario);
    Optional<Resena> buscarPorUsuarioYJuego(int idUsuario, int idJuego);
    Resena insertar(Resena resena);
    void actualizar(Resena resena);
    void eliminar(int idResena);
}
