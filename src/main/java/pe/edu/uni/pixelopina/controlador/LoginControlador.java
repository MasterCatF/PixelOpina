package pe.edu.uni.pixelopina.controlador;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import pe.edu.uni.pixelopina.PixelOpinaApp;
import pe.edu.uni.pixelopina.servicio.ServicioException;
import pe.edu.uni.pixelopina.servicio.Servicios;

/** Controlador de login.fxml. */
public class LoginControlador {

    @FXML private TextField txtUsuario;
    @FXML private PasswordField txtClave;
    @FXML private Button btnIngresar;
    @FXML private Label lblError;
    @FXML private Label lblEstado;
    @FXML private ProgressIndicator spinner;

    @FXML
    private void initialize() {
        lblError.setText("");
        btnIngresar.setDisable(true);
        txtClave.setOnKeyPressed(e -> { if (e.getCode() == KeyCode.ENTER) ingresar(); });
        txtUsuario.setOnKeyPressed(e -> { if (e.getCode() == KeyCode.ENTER) txtClave.requestFocus(); });
        // La conexión a la base se prepara en segundo plano para no congelar la ventana.
        Task<Servicios> tarea = new Task<>() {
            @Override protected Servicios call() { return Servicios.get(); }
        };
        tarea.setOnSucceeded(e -> {
            spinner.setVisible(false);
            btnIngresar.setDisable(false);
            Servicios s = tarea.getValue();
            lblEstado.setText((s.modoDemo() ? "● " : "● Conectado a ") + s.origenDatos());
            lblEstado.getStyleClass().add(s.modoDemo() ? "estado-demo" : "estado-ok");
        });
        tarea.setOnFailed(e -> {
            spinner.setVisible(false);
            lblEstado.setText("Error al iniciar: " + tarea.getException().getMessage());
        });
        Thread hilo = new Thread(tarea, "inicio-servicios");
        hilo.setDaemon(true);
        hilo.start();
    }

    @FXML
    private void ingresar() {
        if (btnIngresar.isDisabled()) return;
        try {
            Servicios.get().auth().iniciarSesion(txtUsuario.getText(), txtClave.getText().toCharArray());
            PixelOpinaApp.navegarA("principal.fxml");
        } catch (ServicioException ex) {
            lblError.setText(ex.getMessage());
            txtClave.clear();
            txtClave.requestFocus();
        }
    }

    @FXML
    private void irARegistro() {
        PixelOpinaApp.navegarA("registro.fxml");
    }
}
