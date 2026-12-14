package pe.edu.uni.pixelopina.controlador;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import pe.edu.uni.pixelopina.PixelOpinaApp;
import pe.edu.uni.pixelopina.modelo.Usuario;
import pe.edu.uni.pixelopina.seguridad.SesionUsuario;
import pe.edu.uni.pixelopina.servicio.Servicios;
import pe.edu.uni.pixelopina.vista.*;

import java.util.List;
import java.util.function.Supplier;

/** Controlador de principal.fxml: menú lateral y área de contenido. */
public class PrincipalControlador implements Navegador {

    @FXML private StackPane contenido;
    @FXML private VBox menu;
    @FXML private VBox menuAdmin;
    @FXML private Label lblUsuario;
    @FXML private Label lblRol;
    @FXML private Label lblAvatar;
    @FXML private Label lblOrigen;
    @FXML private Button btnTema;
    @FXML private Button btnCatalogo;
    @FXML private Button btnRecomendados;
    @FXML private Button btnMisResenas;
    @FXML private Button btnEstadisticas;
    @FXML private Button btnAdminJuegos;
    @FXML private Button btnAdminUsuarios;
    @FXML private Button btnModeracion;

    @FXML
    private void initialize() {
        Usuario u = SesionUsuario.actual();
        lblUsuario.setText(u.nombreUsuario());
        lblRol.setText(u.esAdmin() ? "Administrador" : "Jugador" + (u.rangoEdad() != null ? " · " + u.rangoEdad() : ""));
        lblAvatar.setText(u.nombreUsuario().substring(0, 1).toUpperCase());
        menuAdmin.setVisible(u.esAdmin());
        menuAdmin.setManaged(u.esAdmin());
        Servicios s = Servicios.get();
        lblOrigen.setText((s.modoDemo() ? "● " : "● Base de datos: ") + s.origenDatos());
        actualizarTextoTema();

        btnCatalogo.setOnAction(e -> abrir(btnCatalogo, () -> new CatalogoVista(this)));
        btnRecomendados.setOnAction(e -> abrir(btnRecomendados, () -> new RecomendacionesVista(this)));
        btnMisResenas.setOnAction(e -> abrir(btnMisResenas, () -> new MisResenasVista(this)));
        btnEstadisticas.setOnAction(e -> abrir(btnEstadisticas, DashboardVista::new));
        btnAdminJuegos.setOnAction(e -> abrir(btnAdminJuegos, () -> new AdminJuegosVista(this)));
        btnAdminUsuarios.setOnAction(e -> abrir(btnAdminUsuarios, AdminUsuariosVista::new));
        btnModeracion.setOnAction(e -> abrir(btnModeracion, () -> new ModeracionVista(this)));
        btnCatalogo.fire();
    }

    private void abrir(Button origen, Supplier<Node> vista) {
        List.of(btnCatalogo, btnRecomendados, btnMisResenas, btnEstadisticas, btnAdminJuegos, btnAdminUsuarios, btnModeracion)
                .forEach(b -> b.getStyleClass().remove("activo"));
        origen.getStyleClass().add("activo");
        mostrar(vista.get());
    }

    @Override
    public void mostrar(Node vista) {
        contenido.getChildren().setAll(vista);
        Componentes.animarEntrada(vista);
    }

    @Override
    public void abrirJuego(int idJuego) {
        mostrar(new DetalleJuegoVista(this, idJuego));
    }

    @Override
    public void irACatalogo() {
        btnCatalogo.fire();
    }

    @FXML
    private void alternarTema() {
        PixelOpinaApp.alternarTema();
        actualizarTextoTema();
    }

    private void actualizarTextoTema() {
        btnTema.setText(PixelOpinaApp.isTemaOscuro() ? "☀  Tema claro" : "☾  Tema oscuro");
    }

    @FXML
    private void cerrarSesion() {
        Servicios.get().auth().cerrarSesion();
        PixelOpinaApp.navegarA("login.fxml");
    }
}
