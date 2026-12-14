package pe.edu.uni.pixelopina.dao;

import pe.edu.uni.pixelopina.modelo.Comentario;

import java.util.List;

public interface ComentarioDAO {
    List<Comentario> listarTodos();
    List<Comentario> listarPorResena(int idResena);
    Comentario insertar(Comentario comentario);
    void eliminar(int idComentario);
}
