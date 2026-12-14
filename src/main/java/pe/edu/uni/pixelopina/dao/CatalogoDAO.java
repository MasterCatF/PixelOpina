package pe.edu.uni.pixelopina.dao;

import pe.edu.uni.pixelopina.modelo.ClasificacionEdad;
import pe.edu.uni.pixelopina.modelo.Genero;

import java.util.List;

/** Tablas de catálogo: GENERO y CLASIFICACION_EDAD. */
public interface CatalogoDAO {
    List<Genero> listarGeneros();
    List<ClasificacionEdad> listarClasificaciones();
}
