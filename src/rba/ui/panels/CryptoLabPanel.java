package rba.ui.panels;

import rba.security.PasswordHasher;
import rba.security.PasswordPolicy;
import rba.ui.Theme;
import rba.ui.components.Badge;
import rba.ui.components.Icons;
import rba.ui.components.ModernButton;
import rba.ui.components.RoundedPanel;
import rba.ui.components.UI;

import javax.swing.JComponent;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.geom.RoundRectangle2D;
import java.util.HashMap;
import java.util.Map;

/** Laboratorio didáctico: hashing, salting, efecto avalancha y tablas rainbow. */
public class CryptoLabPanel extends JPanel implements Refreshable {

    private static final String[] COMMON = {"123456", "password", "12345678", "qwerty", "123456789", "12345",
            "111111", "1234567", "admin", "contraseña", "password1", "abc123", "iloveyou", "000000", "qwerty123",
            "admin123", "letmein", "welcome", "monkey", "dragon", "football", "sunshine", "master", "hola123",
            "peru2024", "lima123", "Password1", "Admin123", "Qwerty123"};

    /** "Tabla rainbow" simplificada: hash SHA-256 sin salt → contraseña. HashMap O(1). */
    private static final Map<String, String> RAINBOW = new HashMap<>();

    static {
        for (String p : COMMON) RAINBOW.put(PasswordHasher.sha256Hex(p), p);
    }

    // generador
    private final JTextField input = UI.textField(20);
    private final JSpinner iterations = new JSpinner(new SpinnerNumberModel(PasswordHasher.DEFAULT_ITERATIONS, 1, 500_000, 1000));
    private final JTextField saltField = UI.monoField("");
    private final JTextArea plainHash = UI.monoArea(2);
    private final JTextArea saltedHash = UI.monoArea(2);
    private final JLabel timing = UI.label(" ", 12f, false, Theme.TEXT_DIM);
    private String salt = PasswordHasher.generateSalt();

    // mismo password, distinto salt
    private final JTextArea twinA = UI.monoArea(2);
    private final JTextArea twinB = UI.monoArea(2);
    private final JLabel twinSaltA = UI.label(" ", 11.5f, false, Theme.TEXT_MUTED);
    private final JLabel twinSaltB = UI.label(" ", 11.5f, false, Theme.TEXT_MUTED);

    // avalancha
    private final JTextField avA = UI.textField(16);
    private final JTextField avB = UI.textField(16);
    private final JEditorPane avHashA = htmlPane();
    private final JEditorPane avHashB = htmlPane();
    private final DiffBar diffBar = new DiffBar();
    private final JLabel diffLabel = UI.label(" ", 12.5f, true, Theme.TEXT);

    // rainbow
    private final JTextField rbInput = UI.textField(16);
    private final RoundedPanel rbPlain = resultBox();
    private final RoundedPanel rbSalted = resultBox();

    public CryptoLabPanel() {
        super(new BorderLayout());
        setOpaque(false);
        UI.styleSpinner(iterations);

        JPanel content = UI.transparent(new BorderLayout(0, 16));
        content.setBorder(UI.pad(20, 26, 20, 26));
        content.add(UI.pageHeader("Laboratorio criptográfico",
                "Experimenta con SHA-256, salting, key stretching y por qué nunca se guarda una contraseña en texto plano"),
                BorderLayout.NORTH);

        JPanel grid = UI.transparent(new GridLayout(2, 2, 16, 16));
        grid.add(buildGenerator());
        grid.add(buildTwins());
        grid.add(buildAvalanche());
        grid.add(buildRainbow());
        content.add(grid, BorderLayout.CENTER);
        add(UI.page(content), BorderLayout.CENTER);

        input.setText("Franco2026!");
        avA.setText("Seguridad2026");
        avB.setText("Seguridad2027");
        rbInput.setText("qwerty123");
        listen(input, this::updateGenerator);
        listen(avA, this::updateAvalanche);
        listen(avB, this::updateAvalanche);
        listen(rbInput, this::updateRainbow);
        iterations.addChangeListener(e -> updateGenerator());
        updateGenerator();
        updateAvalanche();
        updateRainbow();
    }

    // =================================================================== tarjetas

    private JComponent buildGenerator() {
        JPanel body = UI.vbox();
        JPanel row = UI.transparent(new BorderLayout(10, 0));
        row.add(UI.field("Contraseña de prueba", input), BorderLayout.CENTER);
        iterations.setPreferredSize(new Dimension(120, 38));
        row.add(UI.field("Iteraciones", iterations), BorderLayout.EAST);
        row.setAlignmentX(0f);
        body.add(row);
        body.add(UI.vgap(10));
        ModernButton newSalt = new ModernButton("Nuevo salt", Icons.Type.REFRESH, ModernButton.Style.SECONDARY);
        newSalt.addActionListener(e -> {
            salt = PasswordHasher.generateSalt();
            updateGenerator();
        });
        JPanel saltRow = UI.transparent(new BorderLayout(10, 0));
        saltRow.add(saltField, BorderLayout.CENTER);
        saltRow.add(newSalt, BorderLayout.EAST);
        body.add(UI.field("Salt aleatorio · 16 bytes en Base64", saltRow));
        body.add(UI.vgap(10));
        plainHash.setForeground(Theme.WARNING);
        body.add(UI.field("SHA-256(contraseña) · sin salt (inseguro)", fixed(UI.framed(plainHash))));
        body.add(UI.vgap(10));
        saltedHash.setForeground(Theme.SUCCESS);
        body.add(UI.field("SHA-256(salt + contraseña) × iteraciones · lo que se almacena", fixed(UI.framed(saltedHash))));
        body.add(UI.vgap(8));
        timing.setAlignmentX(0f);
        body.add(timing);
        RoundedPanel c = UI.card("Generador de hash", "Cambia la contraseña o las iteraciones y observa el resultado", top(body));
        c.accent(Theme.ACCENT);
        return c;
    }

    private JComponent buildTwins() {
        JPanel body = UI.vbox();
        body.add(UI.paragraph("Dos usuarios eligen la misma contraseña «Franco2026!». Gracias al salt único de cada uno, "
                + "los hashes almacenados son completamente distintos: un atacante no puede saber que comparten contraseña "
                + "ni reutilizar el trabajo de crackear uno para el otro.", Theme.TEXT_DIM, 12.5f));
        body.add(UI.vgap(12));
        body.add(twin("Usuario A", twinSaltA, twinA, Theme.CYAN));
        body.add(UI.vgap(10));
        body.add(twin("Usuario B", twinSaltB, twinB, Theme.PURPLE));
        body.add(UI.vgap(10));
        ModernButton again = new ModernButton("Regenerar salts", Icons.Type.REFRESH, ModernButton.Style.SECONDARY);
        again.addActionListener(e -> updateTwins());
        JPanel r = UI.transparent(new BorderLayout());
        Badge ok = new Badge("Los hashes NO coinciden", Theme.SUCCESS);
        ok.setIcon(Icons.of(Icons.Type.CHECK, 13, Theme.SUCCESS));
        r.add(ok, BorderLayout.WEST);
        r.add(again, BorderLayout.EAST);
        r.setAlignmentX(0f);
        r.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        body.add(r);
        updateTwins();
        RoundedPanel c = UI.card("Misma contraseña, distinto salt", "Por qué el salting derrota a las tablas precalculadas", top(body));
        c.accent(Theme.PURPLE);
        return c;
    }

    private JComponent twin(String who, JLabel saltLbl, JTextArea hash, Color c) {
        JPanel p = UI.vbox();
        JPanel head = UI.transparent(new BorderLayout());
        head.add(UI.label(who, 12.5f, true, c), BorderLayout.WEST);
        saltLbl.setFont(Theme.mono(11f));
        head.add(saltLbl, BorderLayout.EAST);
        head.setAlignmentX(0f);
        head.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        p.add(head);
        p.add(UI.vgap(4));
        hash.setForeground(c);
        JComponent f = fixed(UI.framed(hash));
        f.setAlignmentX(0f);
        p.add(f);
        p.setAlignmentX(0f);
        return p;
    }

    private JComponent buildAvalanche() {
        JPanel body = UI.vbox();
        JPanel inputs = UI.transparent(new GridLayout(1, 2, 10, 0));
        inputs.add(UI.field("Texto A", avA));
        inputs.add(UI.field("Texto B (cambia un carácter)", avB));
        inputs.setAlignmentX(0f);
        body.add(inputs);
        body.add(UI.vgap(10));
        body.add(UI.field("SHA-256(A)", fixed(UI.framed(avHashA))));
        body.add(UI.vgap(8));
        body.add(UI.field("SHA-256(B) · en rojo los dígitos que cambian", fixed(UI.framed(avHashB))));
        body.add(UI.vgap(12));
        diffBar.setAlignmentX(0f);
        diffBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 16));
        body.add(diffBar);
        body.add(UI.vgap(6));
        diffLabel.setAlignmentX(0f);
        body.add(diffLabel);
        RoundedPanel c = UI.card("Efecto avalancha", "Un cambio mínimo en la entrada altera ~50% de los bits del hash", top(body));
        c.accent(Theme.WARNING);
        return c;
    }

    private JComponent buildRainbow() {
        JPanel body = UI.vbox();
        body.add(UI.paragraph("El atacante robó la base de datos y tiene una tabla precalculada (HashMap hash → contraseña) "
                + "con " + RAINBOW.size() + " contraseñas comunes. Escribe una contraseña y comprueba si la descubre.",
                Theme.TEXT_DIM, 12.5f));
        body.add(UI.vgap(10));
        body.add(UI.field("Contraseña de la víctima", rbInput));
        body.add(UI.vgap(12));
        JPanel boxes = UI.transparent(new GridLayout(1, 2, 10, 0));
        boxes.add(rbPlain);
        boxes.add(rbSalted);
        boxes.setAlignmentX(0f);
        boxes.setPreferredSize(new Dimension(300, 140));
        boxes.setMaximumSize(new Dimension(Integer.MAX_VALUE, 160));
        body.add(boxes);
        RoundedPanel c = UI.card("Ataque con tabla rainbow", "Hash sin salt vs. hash con salt", top(body));
        c.accent(Theme.DANGER);
        return c;
    }

    // =================================================================== lógica

    private void updateGenerator() {
        String pw = input.getText();
        int it = (Integer) iterations.getValue();
        saltField.setText(salt);
        plainHash.setText(split(PasswordHasher.sha256Hex(pw)));
        long t0 = System.nanoTime();
        saltedHash.setText(split(PasswordHasher.hash(pw.toCharArray(), salt, it)));
        double ms = (System.nanoTime() - t0) / 1_000_000.0;
        double perSec = ms <= 0 ? 0 : 1000.0 / ms;
        timing.setIcon(Icons.of(Icons.Type.CLOCK, 14, Theme.TEXT_DIM));
        timing.setText(String.format("%,d iteraciones en %.2f ms → un atacante solo podría probar ≈ %,.0f contraseñas/s por núcleo",
                it, ms, perSec));
    }

    private void updateTwins() {
        String pw = "Franco2026!";
        String sa = PasswordHasher.generateSalt(), sb = PasswordHasher.generateSalt();
        twinSaltA.setText("salt " + sa.substring(0, 12) + "…");
        twinSaltB.setText("salt " + sb.substring(0, 12) + "…");
        twinA.setText(split(PasswordHasher.hash(pw.toCharArray(), sa, PasswordHasher.DEFAULT_ITERATIONS)));
        twinB.setText(split(PasswordHasher.hash(pw.toCharArray(), sb, PasswordHasher.DEFAULT_ITERATIONS)));
    }

    private void updateAvalanche() {
        String ha = PasswordHasher.sha256Hex(avA.getText());
        String hb = PasswordHasher.sha256Hex(avB.getText());
        StringBuilder a = new StringBuilder(), b = new StringBuilder();
        for (int i = 0; i < ha.length(); i++) {
            boolean same = ha.charAt(i) == hb.charAt(i);
            a.append(span(ha.charAt(i), same ? "#A5F3FC" : "#FCD34D"));
            b.append(span(hb.charAt(i), same ? "#A5F3FC" : "#F87171"));
        }
        avHashA.setText(html(a.toString()));
        avHashB.setText(html(b.toString()));
        int bits = PasswordHasher.bitDifference(ha, hb);
        diffBar.setFraction(bits / 256.0);
        diffLabel.setText(bits + " de 256 bits distintos (" + Math.round(bits * 100 / 256.0) + "%)"
                + (avA.getText().equals(avB.getText()) ? " · las entradas son iguales" : ""));
        diffLabel.setForeground(bits > 90 ? Theme.WARNING : Theme.TEXT);
    }

    private void updateRainbow() {
        String pw = rbInput.getText();
        String plain = PasswordHasher.sha256Hex(pw);
        String found = RAINBOW.get(plain);
        String salted = PasswordHasher.hash(pw.toCharArray(), PasswordHasher.generateSalt(), PasswordHasher.DEFAULT_ITERATIONS);
        fillBox(rbPlain, "Sin salt", plain, found != null,
                found != null ? "¡Descubierta! Era «" + found + "»" : (PasswordPolicy.isCommon(pw) ? "Común, pero no está en esta tabla" : "No está en la tabla"));
        fillBox(rbSalted, "Con salt + 10.000 iteraciones", salted, false,
                "Imposible: la tabla tendría que recalcularse para cada salt");
    }

    // =================================================================== helpers

    private void fillBox(RoundedPanel box, String title, String hash, boolean cracked, String verdict) {
        box.removeAll();
        Color c = cracked ? Theme.DANGER : Theme.SUCCESS;
        box.border(Theme.alpha(c, 140)).accent(c);
        JPanel v = UI.vbox();
        v.add(UI.label(title.toUpperCase(), 10.5f, true, Theme.TEXT_DIM));
        v.add(UI.vgap(6));
        JLabel h = UI.label(hash.substring(0, 24) + "…", 11.5f, false, Theme.TEXT_MUTED);
        h.setFont(Theme.mono(11.5f));
        v.add(h);
        v.add(UI.vgap(10));
        JLabel res = UI.label(cracked ? "CONTRASEÑA EXPUESTA" : "PROTEGIDA", 14f, true, c);
        res.setIcon(Icons.of(cracked ? Icons.Type.UNLOCK : Icons.Type.LOCK, 18, c));
        res.setIconTextGap(8);
        v.add(res);
        v.add(UI.vgap(6));
        v.add(UI.label("<html>" + verdict + "</html>", 12f, false, Theme.TEXT_DIM));
        box.add(v, BorderLayout.NORTH);
        box.revalidate();
        box.repaint();
    }

    private static RoundedPanel resultBox() {
        RoundedPanel p = new RoundedPanel(new BorderLayout());
        p.setBackground(Theme.SURFACE);
        p.radius(14);
        p.setBorder(UI.pad(14, 14, 12, 14));
        return p;
    }

    private static JEditorPane htmlPane() {
        JEditorPane p = new JEditorPane("text/html", "");
        p.setEditable(false);
        p.setOpaque(false);
        p.setBorder(UI.pad(8, 10, 8, 10));
        UI.noAutoScroll(p);
        return p;
    }

    /** Parte un hash hex de 64 caracteres en dos líneas de 32. */
    private static String split(String hex) {
        return hex.length() > 32 ? hex.substring(0, 32) + "\n" + hex.substring(32) : hex;
    }

    private static String span(char ch, String color) {
        return "<span style='color:" + color + "'>" + ch + "</span>";
    }

    private static String html(String body) {
        return "<html><body style='font-family:" + Theme.MONO_FAMILY + ",monospace;font-size:11pt;margin:0'>" + body + "</body></html>";
    }

    private static JComponent fixed(JComponent c) {
        c.setPreferredSize(new Dimension(300, 62));
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        return c;
    }

    private static JComponent top(JComponent c) {
        JPanel p = UI.transparent(new BorderLayout());
        p.add(c, BorderLayout.NORTH);
        return p;
    }

    private static void listen(JTextField f, Runnable r) {
        f.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { r.run(); }
            public void removeUpdate(DocumentEvent e) { r.run(); }
            public void changedUpdate(DocumentEvent e) { }
        });
    }

    @Override
    public void refresh() { }

    /** Barra que muestra el porcentaje de bits que cambiaron. */
    private static class DiffBar extends JComponent {
        private double fraction;

        DiffBar() { setPreferredSize(new Dimension(300, 14)); }

        void setFraction(double f) { fraction = f; repaint(); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.hints(g);
            int h = getHeight();
            g.setColor(Theme.INPUT);
            g.fill(new RoundRectangle2D.Double(0, 0, getWidth(), h, h, h));
            g.setPaint(new java.awt.GradientPaint(0, 0, Theme.WARNING, getWidth(), 0, Theme.DANGER));
            g.fill(new RoundRectangle2D.Double(0, 0, getWidth() * fraction, h, h, h));
            g.setColor(Theme.alpha(Color.WHITE, 120));
            int mid = getWidth() / 2;
            g.fillRect(mid, 0, 1, h);
            g.dispose();
        }
    }
}
