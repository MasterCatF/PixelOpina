package pe.edu.uni.pixelopina.herramientas;

import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.WritableImage;
import javafx.stage.Stage;
import pe.edu.uni.pixelopina.PixelOpinaApp;
import pe.edu.uni.pixelopina.servicio.Servicios;

import javax.imageio.ImageIO;
import java.io.File;
import java.util.concurrent.CountDownLatch;

/**
 * Herramienta de documentación: abre la aplicación, recorre todas las pantallas
 * y guarda capturas en docs/capturas (se usan en el documento de sustentación).
 * Ejecutar: mvn -q test-compile exec... o desde IntelliJ (clic derecho > Run).
 */
public class GeneradorCapturas {

    private static final File DESTINO = new File("docs/capturas");

    public static void main(String[] args) throws Exception {
        DESTINO.mkdirs();
        Servicios.get(); // inicializa datos antes de abrir la ventana
        new Thread(() -> javafx.application.Application.launch(PixelOpinaApp.class)).start();
        Thread.sleep(2500);
        Stage st = PixelOpinaApp.getEscenario();
        fx(() -> { st.setWidth(1400); st.setHeight(880); });
        Thread.sleep(1200);
        captura("01_login");

        fx(() -> PixelOpinaApp.navegarA("registro.fxml"));
        Thread.sleep(500);
        fx(() -> {
            ((TextField) st.getScene().lookup("#txtUsuario")).setText("nuevo_jugador");
            ((TextField) st.getScene().lookup("#txtCorreo")).setText("nuevo@pixelopina.test");
            ((PasswordField) st.getScene().lookup("#txtClave")).setText("Clave2025!");
        });
        Thread.sleep(400);
        captura("02_registro");

        String usuario = args.length > 0 ? args[0] : "admin";
        String clave = args.length > 1 ? args[1] : "Admin12345";
        fx(() -> PixelOpinaApp.navegarA("login.fxml"));
        Thread.sleep(1200);
        fx(() -> {
            ((TextField) st.getScene().lookup("#txtUsuario")).setText(usuario);
            ((PasswordField) st.getScene().lookup("#txtClave")).setText(clave);
            ((Button) st.getScene().lookup("#btnIngresar")).fire();
        });
        Thread.sleep(1200);
        captura("03_catalogo");

        String[][] pantallas = {{"#btnRecomendados", "05_recomendados"}, {"#btnMisResenas", "06_mis_resenas"},
                {"#btnEstadisticas", "07_estadisticas"}, {"#btnAdminJuegos", "08_admin_juegos"},
                {"#btnAdminUsuarios", "09_admin_usuarios"}, {"#btnModeracion", "10_moderacion"}};
        for (String[] p : pantallas) {
            fx(() -> ((Button) st.getScene().lookup(p[0])).fire());
            Thread.sleep(1500);
            captura(p[1]);
        }
        // Detalle de juego (Reino Perdido = id 1)
        fx(() -> ((Button) st.getScene().lookup("#btnCatalogo")).fire());
        Thread.sleep(600);
        fx(() -> {
            Node contenido = st.getScene().lookup("#contenido");
            contenido.lookupAll(".tarjeta").stream().findFirst().ifPresent(n ->
                    n.getOnMouseClicked().handle(null));
        });
        Thread.sleep(1200);
        captura("04_detalle_juego");

        fx(PixelOpinaApp::alternarTema);
        fx(() -> ((Button) st.getScene().lookup("#btnEstadisticas")).fire());
        Thread.sleep(1500);
        captura("11_tema_claro");
        Platform.exit();
        System.exit(0);
    }

    private static void captura(String nombre) throws Exception {
        CountDownLatch l = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                Scene s = PixelOpinaApp.getEscenario().getScene();
                WritableImage img = s.snapshot(null);
                ImageIO.write(SwingFXUtils.fromFXImage(img, null), "png", new File(DESTINO, nombre + ".png"));
                System.out.println("Captura: " + nombre);
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                l.countDown();
            }
        });
        l.await();
    }

    private static void fx(Runnable r) throws InterruptedException {
        CountDownLatch l = new CountDownLatch(1);
        Platform.runLater(() -> {
            try { r.run(); } catch (Exception e) { e.printStackTrace(); } finally { l.countDown(); }
        });
        l.await();
    }
}
