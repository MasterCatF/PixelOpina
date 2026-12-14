package pe.edu.uni.pixelopina.controlador;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import pe.edu.uni.pixelopina.PixelOpinaApp;
import pe.edu.uni.pixelopina.modelo.RangoEdad;
import pe.edu.uni.pixelopina.servicio.ServicioException;
import pe.edu.uni.pixelopina.servicio.Servicios;
import pe.edu.uni.pixelopina.servicio.Validador;

/** Controlador de registro.fxml. */
public class RegistroControlador {

    private static final String[] NIVELES = {"Muy débil", "Débil", "Aceptable", "Fuerte", "Muy fuerte"};

    @FXML private TextField txtUsuario;
    @FXML private TextField txtCorreo;
    @FXML private PasswordField txtClave;
    @FXML private PasswordField txtConfirmar;
    @FXML private ComboBox<RangoEdad> cboEdad;
    @FXML private ProgressBar barFortaleza;
    @FXML private Label lblFortaleza;
    @FXML private Label lblError;

    @FXML
    private void initialize() {
        cboEdad.setItems(FXCollections.observableArrayList(RangoEdad.values()));
        lblError.setText("");
        txtClave.textProperty().addListener((o, a, n) -> {
            int f = Validador.fortalezaClave(n);
            barFortaleza.setProgress(f / 4.0);
            lblFortaleza.setText(n.isEmpty() ? "" : NIVELES[f]);
            barFortaleza.getStyleClass().removeAll("fuerza-baja", "fuerza-media", "fuerza-alta");
            barFortaleza.getStyleClass().add(f <= 1 ? "fuerza-baja" : f == 2 ? "fuerza-media" : "fuerza-alta");
        });
    }

    @FXML
    private void registrar() {
        try {
            Servicios.get().auth().registrar(txtUsuario.getText().strip(), txtCorreo.getText().strip(),
                    txtClave.getText().toCharArray(), txtConfirmar.getText().toCharArray(), cboEdad.getValue());
            Alert ok = new Alert(Alert.AlertType.INFORMATION, "¡Cuenta creada! Ya puedes iniciar sesión.", ButtonType.OK);
            ok.setHeaderText("Registro exitoso");
            ok.initOwner(PixelOpinaApp.getEscenario());
            ok.showAndWait();
            PixelOpinaApp.navegarA("login.fxml");
        } catch (ServicioException ex) {
            lblError.setText(ex.getMessage());
        }
    }

    @FXML
    private void volver() {
        PixelOpinaApp.navegarA("login.fxml");
    }
}
