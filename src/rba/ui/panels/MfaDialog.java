package rba.ui.panels;

import rba.model.AuthResult;
import rba.model.AuthStatus;
import rba.model.MfaChallenge;
import rba.model.RiskFactor;
import rba.service.AuthenticationService;
import rba.ui.Theme;
import rba.ui.components.Icons;
import rba.ui.components.ModernButton;
import rba.ui.components.RoundedPanel;
import rba.ui.components.UI;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.Duration;
import java.time.LocalDateTime;

/** Diálogo modal para el segundo factor (OTP simulado). */
public class MfaDialog extends JDialog {

    private final AuthenticationService auth;
    private final MfaChallenge challenge;
    private final JTextField codeField = new JTextField(8);
    private final JLabel error = UI.label(" ", 12f, false, Theme.DANGER);
    private final JLabel countdown = UI.label("", 12f, true, Theme.TEXT_DIM);
    private final CountdownBar bar = new CountdownBar();
    private final Timer timer;
    private AuthResult result;

    public static AuthResult prompt(Window owner, AuthenticationService auth, AuthResult pending) {
        MfaDialog d = new MfaDialog(owner, auth, pending);
        d.setVisible(true);
        return d.result;
    }

    private MfaDialog(Window owner, AuthenticationService auth, AuthResult pending) {
        super(owner, "Verificación en dos pasos", ModalityType.APPLICATION_MODAL);
        this.auth = auth;
        this.challenge = pending.challenge();
        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0));

        RoundedPanel root = new RoundedPanel(new BorderLayout(0, 16));
        root.setBackground(new Color(0x111B2E));
        root.border(Theme.alpha(Theme.WARNING, 140)).accent(Theme.WARNING).radius(20);
        root.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        // ---------------------------------------------------------------- cabecera
        JPanel head = UI.transparent(new BorderLayout(14, 0));
        JComponent ic = new JComponent() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.hints(g);
                g.setColor(Theme.alpha(Theme.WARNING, 45));
                g.fill(new RoundRectangle2D.Double(0, 0, 48, 48, 14, 14));
                Icons.of(Icons.Type.SHIELD, 26, Theme.WARNING).paintIcon(this, g, 11, 11);
                g.dispose();
            }
        };
        ic.setPreferredSize(new Dimension(48, 48));
        head.add(ic, BorderLayout.WEST);
        JPanel ht = UI.vbox();
        ht.add(UI.label("Verificación en dos pasos", 18f, true, Theme.TEXT));
        JLabel sub = UI.dim("Contexto inusual detectado · riesgo " + pending.assessment().score() + "/100 ("
                + pending.assessment().level().getLabel().toLowerCase() + ")");
        sub.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        ht.add(sub);
        head.add(ht, BorderLayout.CENTER);
        enableDrag(head);
        root.add(head, BorderLayout.NORTH);

        // ---------------------------------------------------------------- cuerpo
        JPanel body = UI.vbox();
        StringBuilder reasons = new StringBuilder("<html><div style='width:360px'>");
        int n = 0;
        for (RiskFactor f : pending.assessment().factors()) {
            if (f.points() <= 0 || n++ >= 4) continue;
            reasons.append("<span style='color:#F59E0B'>&#9679;</span>&nbsp; ").append(f.title())
                    .append(" <span style='color:#62718C'>(+").append(f.points()).append(")</span><br>");
        }
        reasons.append("</div></html>");
        JLabel why = UI.label(reasons.toString(), 12.5f, false, Theme.TEXT_DIM);
        why.setAlignmentX(0f);
        body.add(UI.fieldLabel("Motivos del desafío"));
        body.add(why);
        body.add(UI.vgap(14));

        // teléfono simulado con el código
        RoundedPanel phone = new RoundedPanel(new BorderLayout(12, 0));
        phone.setBackground(new Color(0x0B1322));
        phone.border(Theme.BORDER_LIGHT).radius(14);
        phone.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JLabel phoneIcon = new JLabel(Icons.of(Icons.Type.PHONE, 26, Theme.CYAN));
        phone.add(phoneIcon, BorderLayout.WEST);
        JPanel sms = UI.vbox();
        sms.add(UI.label("SMS simulado · dispositivo de confianza de " + pending.context().username(), 11f, true, Theme.TEXT_MUTED));
        String code = challenge.getCode();
        JLabel codeLbl = UI.label("Sentinel: tu código es  " + code.substring(0, 3) + " " + code.substring(3), 15f, true, Theme.CYAN);
        codeLbl.setFont(Theme.mono(16f).deriveFont(java.awt.Font.BOLD));
        codeLbl.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        sms.add(codeLbl);
        phone.add(sms, BorderLayout.CENTER);
        phone.setAlignmentX(0f);
        phone.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        body.add(phone);
        body.add(UI.vgap(16));

        // campo del código
        UI.styleField(codeField);
        codeField.setFont(Theme.mono(28f).deriveFont(java.awt.Font.BOLD));
        codeField.setHorizontalAlignment(SwingConstants.CENTER);
        ((AbstractDocument) codeField.getDocument()).setDocumentFilter(new DigitsFilter(6));
        codeField.addActionListener(e -> verify());
        body.add(UI.field("Código de verificación (6 dígitos)", codeField));
        body.add(UI.vgap(10));

        JPanel cd = UI.transparent(new BorderLayout(10, 0));
        cd.add(bar, BorderLayout.CENTER);
        cd.add(countdown, BorderLayout.EAST);
        cd.setAlignmentX(0f);
        cd.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        body.add(cd);
        body.add(UI.vgap(6));
        error.setAlignmentX(0f);
        body.add(error);
        root.add(body, BorderLayout.CENTER);

        // ---------------------------------------------------------------- acciones
        JPanel actions = UI.transparent(new GridLayout(1, 2, 10, 0));
        ModernButton cancel = new ModernButton("Cancelar", Icons.Type.CROSS, ModernButton.Style.GHOST);
        ModernButton ok = new ModernButton("Verificar código", Icons.Type.CHECK, ModernButton.Style.WARNING);
        cancel.addActionListener(e -> cancel());
        ok.addActionListener(e -> verify());
        actions.add(cancel);
        actions.add(ok);
        JPanel south = UI.transparent(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        south.add(actions);
        root.add(south, BorderLayout.SOUTH);

        getRootPane().registerKeyboardAction(e -> cancel(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        setContentPane(root);
        pack();
        setSize(Math.max(getWidth(), 480), getHeight());
        setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 20, 20));
        setLocationRelativeTo(owner);

        timer = new Timer(250, e -> updateCountdown());
        timer.start();
        updateCountdown();
        codeField.requestFocusInWindow();
    }

    private void updateCountdown() {
        long total = Math.max(1, auth.getConfig().getOtpSeconds());
        long left = Math.max(0, Duration.between(LocalDateTime.now(), challenge.getExpiresAt()).getSeconds());
        countdown.setText(String.format("Expira en %02d:%02d", left / 60, left % 60));
        bar.setFraction(left / (double) total);
        if (challenge.isExpired(LocalDateTime.now())) {
            AuthResult r = auth.verifyMfa(challenge.getId(), "");
            close(r);
        }
    }

    private void verify() {
        String code = codeField.getText().trim();
        if (code.length() != 6) {
            error.setText("Introduce los 6 dígitos del código.");
            return;
        }
        AuthResult r = auth.verifyMfa(challenge.getId(), code);
        if (r.status() == AuthStatus.MFA_FAILED && r.challenge() != null) {
            error.setText(r.message());
            codeField.setText("");
            codeField.requestFocusInWindow();
            return;
        }
        close(r);
    }

    private void cancel() {
        auth.cancelMfa(challenge.getId());
        close(null);
    }

    private void close(AuthResult r) {
        timer.stop();
        result = r;
        dispose();
    }

    private void enableDrag(JComponent c) {
        MouseAdapter ma = new MouseAdapter() {
            private Point start;
            @Override public void mousePressed(MouseEvent e) { start = e.getPoint(); }
            @Override public void mouseDragged(MouseEvent e) {
                Point p = getLocation();
                setLocation(p.x + e.getX() - start.x, p.y + e.getY() - start.y);
            }
        };
        c.addMouseListener(ma);
        c.addMouseMotionListener(ma);
    }

    /** Barra de cuenta regresiva. */
    private static class CountdownBar extends JComponent {
        private double fraction = 1;

        CountdownBar() { setPreferredSize(new Dimension(200, 8)); }

        void setFraction(double f) { fraction = Math.max(0, Math.min(1, f)); repaint(); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.hints(g);
            int h = 8, y = (getHeight() - h) / 2;
            g.setColor(Theme.INPUT);
            g.fill(new RoundRectangle2D.Double(0, y, getWidth(), h, h, h));
            Color c = fraction > 0.5 ? Theme.SUCCESS : fraction > 0.2 ? Theme.WARNING : Theme.DANGER;
            g.setColor(c);
            g.fill(new RoundRectangle2D.Double(0, y, getWidth() * fraction, h, h, h));
            g.dispose();
        }
    }

    /** Solo permite dígitos, con longitud máxima. */
    static class DigitsFilter extends DocumentFilter {
        private final int max;
        DigitsFilter(int max) { this.max = max; }

        @Override
        public void insertString(FilterBypass fb, int offset, String s, AttributeSet a) throws BadLocationException {
            replace(fb, offset, 0, s, a);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String s, AttributeSet a) throws BadLocationException {
            if (s == null) return;
            String digits = s.replaceAll("\\D", "");
            int room = max - (fb.getDocument().getLength() - length);
            if (room <= 0) return;
            if (digits.length() > room) digits = digits.substring(0, room);
            super.replace(fb, offset, length, digits, a);
        }
    }
}
