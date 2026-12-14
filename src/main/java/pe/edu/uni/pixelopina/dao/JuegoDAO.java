package pe.edu.uni.pixelopina.dao;

import pe.edu.uni.pixelopina.modelo.Juego;

import java.util.List;
import java.util.Optional;

public interface JuegoDAO {
    List<Juego> listar();
    Optional<Juego> buscarPorId(int idJuego);
    Juego insertar(Juego juego);
    void actualizar(Juego juego);
    void eliminar(int idJuego);
}
