package pe.edu.uni.pixelopina.vista;

import javafx.scene.Node;

/** Permite a las vistas navegar sin conocer al controlador principal. */
public interface Navegador {
    void mostrar(Node vista);
    void abrirJuego(int idJuego);
    void irACatalogo();
}
