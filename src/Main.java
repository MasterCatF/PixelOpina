import rba.service.SecuritySystem;
import rba.ui.MainFrame;
import rba.ui.SplashWindow;
import rba.ui.Theme;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.util.List;

/**
 * Sentinel RBA — Simulador de Sistema de Autenticación Basada en Riesgo (Risk-Based Authentication).
 *
 * <p>Punto de entrada. Ejecuta esta clase desde IntelliJ IDEA (botón ▶ junto a {@code main}).</p>
 *
 * <ul>
 *   <li>Criptografía: SHA-256 + salt aleatorio + iteraciones ({@code rba.security})</li>
 *   <li>Análisis de riesgo: reglas sobre HashMap/HashSet ({@code rba.risk})</li>
 *   <li>Sesiones y auditoría con LocalDateTime en {@code logs/} ({@code rba.session}, {@code rba.audit})</li>
 * </ul>
 */
public class Main {

    public static void main(String[] args) {
        Theme.install();
        SwingUtilities.invokeLater(() -> {
            SplashWindow splash = new SplashWindow();
            splash.setVisible(true);

            new SwingWorker<SecuritySystem, Object[]>() {
                @Override
                protected SecuritySystem doInBackground() throws Exception {
                    step(0.15, "Cargando almacén de credenciales…", 250);
                    step(0.35, "Generando salts con SecureRandom y hashes SHA-256…", 200);
                    SecuritySystem sys = new SecuritySystem();
                    step(0.65, "Construyendo perfiles de comportamiento…", 250);
                    step(0.85, "Activando reglas del motor de riesgo…", 250);
                    step(1.0, "Abriendo registro de auditoría…", 200);
                    return sys;
                }

                private void step(double f, String text, long ms) throws InterruptedException {
                    publish(new Object[]{f, text});
                    Thread.sleep(ms);
                }

                @Override
                protected void process(List<Object[]> chunks) {
                    Object[] last = chunks.get(chunks.size() - 1);
                    splash.progress((Double) last[0], (String) last[1]);
                }

                @Override
                protected void done() {
                    try {
                        MainFrame frame = new MainFrame(get());
                        frame.setVisible(true);
                    } catch (Exception e) {
                        e.printStackTrace();
                        javax.swing.JOptionPane.showMessageDialog(null, "Error al iniciar: " + e.getMessage());
                        System.exit(1);
                    } finally {
                        splash.dispose();
                    }
                }
            }.execute();
        });
    }
}
