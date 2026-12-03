package rba.ui.panels;

import rba.audit.AuditLogger;
import rba.model.AuthResult;
import rba.model.AuthStatus;
import rba.model.EventType;
import rba.model.IpInfo;
import rba.model.User;
import rba.risk.DeviceCatalog;
import rba.risk.NetworkDirectory;
import rba.service.SecuritySystem;
import rba.ui.Theme;
import rba.ui.components.Icons;
import rba.ui.components.ModernButton;
import rba.ui.components.RoundedPanel;
import rba.ui.components.Toast;
import rba.ui.components.UI;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextPane;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Lanza ataques automatizados contra el sistema para observar cómo reacciona el motor RBA. */
public class AttackSimulatorPanel extends JPanel implements Refreshable {

    private enum Attack {
        BRUTE_FORCE("Fuerza bruta", "Un atacante prueba un diccionario de contraseñas contra una sola cuenta.",
                Icons.Type.BOLT, Theme.DANGER),
        STUFFING("Credential stuffing", "Pares usuario/contraseña filtrados de otra web, probados desde una IP.",
                Icons.Type.USERS, Theme.WARNING),
        SPRAYING("Password spraying", "Una contraseña común contra muchas cuentas, rotando IPs de una botnet.",
                Icons.Type.GLOBE, Theme.PURPLE),
        TAKEOVER("Credenciales robadas", "El atacante conoce la contraseña real (phishing) y entra desde otro país.",
                Icons.Type.KEY, Theme.CRITICAL);

        final String title, desc;
        final Icons.Type icon;
        final Color color;

        Attack(String t, String d, Icons.Type i, Color c) { title = t; desc = d; icon = i; color = c; }
    }

    private record Attempt(String user, String password, String ip, String device) { }

    private record Line(String text, Color color, boolean bold, AuthStatus status) { }

    private static final DateTimeFormatter HMS = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String[] DICTIONARY = {"123456", "password", "qwerty", "franco123", "Franco2025!", "admin",
            "letmein", "P@ssw0rd", "Contraseña1", "Verano2026!", "iloveyou", "dragon", "monkey", "abc123", "welcome1",
            "Lima2025", "Peru2026!", "sunshine", "football", "master", "Admin123", "Qwerty!23"};
    private static final String[] BOTNET = {"104.244.72.115", "103.21.244.9", "91.214.124.20", "45.83.12.77",
            "193.32.162.15", "5.188.62.140", "185.156.73.54", "141.98.11.23"};
    private static final String[] VICTIMS = {"franco", "admin", "maria", "jperez", "invitado", "carlos", "lucia",
            "pedro.r", "soporte", "ventas", "rrhh", "contabilidad"};

    private final SecuritySystem sys;
    private Attack selected = Attack.BRUTE_FORCE;
    private final List<AttackCard> cards = new ArrayList<>();
    private final JComboBox<String> targetCombo;
    private final JComboBox<String> ipCombo;
    private final JComboBox<String> deviceCombo;
    private final JSpinner countSpinner = new JSpinner(new SpinnerNumberModel(15, 3, 200, 1));
    private final JSlider speed = new JSlider(20, 800, 220);
    private final JLabel speedLabel = UI.label("220 ms", 12f, true, Theme.TEXT_DIM);
    private final ModernButton start = new ModernButton("Lanzar ataque", Icons.Type.PLAY, ModernButton.Style.DANGER);
    private final ModernButton stop = new ModernButton("Detener", Icons.Type.STOP, ModernButton.Style.SECONDARY);

    private final JTextPane console = new JTextPane();
    private final ProgressRing progress = new ProgressRing();
    private final JLabel cAttempts = counterValue(), cBlocked = counterValue(), cMfa = counterValue(),
            cLocked = counterValue(), cFailed = counterValue(), cSuccess = counterValue();
    private final JLabel summary = UI.label(" ", 13f, true, Theme.TEXT_DIM);
    private int nAttempts, nBlocked, nMfa, nLocked, nFailed, nSuccess, nTotal;
    private SwingWorker<Void, Line> worker;

    public AttackSimulatorPanel(SecuritySystem sys) {
        super(new BorderLayout());
        this.sys = sys;
        setOpaque(false);

        targetCombo = new JComboBox<>(sys.getUsers().findAll().stream().map(User::getUsername).toArray(String[]::new));
        targetCombo.setEditable(true);
        UI.styleCombo(targetCombo);
        targetCombo.setSelectedItem("maria");
        ipCombo = new JComboBox<>(new String[]{"91.214.124.20", "104.244.72.115", "103.21.244.9", "152.231.8.44", "200.48.11.7"});
        ipCombo.setEditable(true);
        UI.styleCombo(ipCombo);
        deviceCombo = new JComboBox<>(DeviceCatalog.ALL.toArray(new String[0]));
        deviceCombo.setEditable(true);
        UI.styleCombo(deviceCombo);
        deviceCombo.setSelectedItem(DeviceCatalog.CURL_BOT);
        UI.styleSpinner(countSpinner);

        UI.styleSlider(speed, Theme.DANGER);
        speed.addChangeListener(e -> speedLabel.setText(speed.getValue() + " ms"));

        JPanel content = UI.transparent(new BorderLayout(0, 16));
        content.setBorder(UI.pad(20, 26, 20, 26));
        ModernButton unlock = new ModernButton("Desbloquear todas las cuentas", Icons.Type.UNLOCK, ModernButton.Style.SECONDARY);
        unlock.addActionListener(e -> {
            int n = 0;
            for (User u : sys.getUsers().findAll()) {
                if (u.getLockedUntil() != null || u.getConsecutiveFailures() > 0) {
                    sys.getAuth().unlockUser(u.getUsername());
                    n++;
                }
            }
            Toast.show(this, "Cuentas restablecidas", n + " cuenta(s) desbloqueadas.", Theme.SUCCESS, Icons.Type.UNLOCK, 2500);
        });
        content.add(UI.pageHeader("Simulador de ataques",
                "Automatiza ataques reales contra el sistema y observa cómo el motor RBA los neutraliza", unlock), BorderLayout.NORTH);

        JPanel main = UI.transparent(new rba.ui.components.ColumnsLayout(16, 410, 1.0));
        main.add(buildConfig());
        main.add(buildMonitor());
        content.add(main, BorderLayout.CENTER);
        add(UI.page(content), BorderLayout.CENTER);

        start.addActionListener(e -> launch());
        stop.addActionListener(e -> { if (worker != null) worker.cancel(true); });
        stop.setEnabled(false);
        select(Attack.BRUTE_FORCE);
        log("Consola lista. Selecciona un tipo de ataque y pulsa «Lanzar ataque».", Theme.TEXT_MUTED, false);
    }

    // =================================================================== UI

    private JComponent buildConfig() {
        JPanel body = UI.vbox();
        JPanel grid = UI.transparent(new GridLayout(2, 2, 10, 10));
        for (Attack a : Attack.values()) {
            AttackCard card = new AttackCard(a);
            cards.add(card);
            grid.add(card);
        }
        grid.setAlignmentX(0f);
        body.add(grid);
        body.add(UI.vgap(16));
        body.add(UI.separator());
        body.add(UI.vgap(6));
        body.add(UI.field("Cuenta objetivo", targetCombo));
        body.add(UI.vgap(10));
        body.add(UI.field("IP del atacante", ipCombo));
        body.add(UI.vgap(10));
        body.add(UI.field("Agente de usuario", deviceCombo));
        body.add(UI.vgap(10));
        JPanel row = UI.transparent(new GridLayout(1, 2, 12, 0));
        row.add(UI.field("Nº de intentos", countSpinner));
        JPanel sp = UI.transparent(new BorderLayout(8, 0));
        sp.add(speed, BorderLayout.CENTER);
        sp.add(speedLabel, BorderLayout.EAST);
        row.add(UI.field("Pausa entre intentos", sp));
        row.setAlignmentX(0f);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        body.add(row);
        body.add(UI.vgap(18));
        JPanel btns = UI.transparent(new BorderLayout(10, 0));
        start.setPreferredSize(new Dimension(200, 44));
        btns.add(start, BorderLayout.CENTER);
        btns.add(stop, BorderLayout.EAST);
        btns.setAlignmentX(0f);
        btns.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        body.add(btns);

        JPanel wrap = UI.transparent(new BorderLayout());
        wrap.add(body, BorderLayout.NORTH);
        RoundedPanel card = UI.card("Configuración del ataque", "Los intentos pasan por el flujo real de autenticación", wrap);
        card.accent(Theme.DANGER);
        return card;
    }

    private JComponent buildMonitor() {
        JPanel top = UI.transparent(new BorderLayout(18, 0));
        progress.setPreferredSize(new Dimension(130, 130));
        top.add(progress, BorderLayout.WEST);
        JPanel counters = UI.transparent(new GridLayout(2, 3, 10, 10));
        counters.add(counter("Intentos", cAttempts, Theme.ACCENT));
        counters.add(counter("Bloqueados RBA", cBlocked, Theme.DANGER));
        counters.add(counter("Detenidos por MFA", cMfa, Theme.WARNING));
        counters.add(counter("Cuenta bloqueada", cLocked, Theme.CRITICAL));
        counters.add(counter("Credenciales inválidas", cFailed, Theme.TEXT_DIM));
        counters.add(counter("Accesos del atacante", cSuccess, Theme.SUCCESS));
        top.add(counters, BorderLayout.CENTER);

        console.setEditable(false);
        console.setBackground(new Color(0x070C16));
        console.setFont(Theme.mono(12.5f));
        console.setBorder(UI.pad(10, 12, 10, 12));
        JScrollPane cs = new JScrollPane(console);
        cs.setBorder(BorderFactory.createEmptyBorder());
        cs.getViewport().setBackground(new Color(0x070C16));
        UI.styleScrollBars(cs);
        RoundedPanel consoleWrap = new RoundedPanel(new BorderLayout());
        consoleWrap.setBackground(new Color(0x070C16));
        consoleWrap.radius(14);
        consoleWrap.setBorder(UI.pad(4, 2, 4, 2));
        JPanel bar = UI.transparent(new BorderLayout());
        bar.setBorder(UI.pad(6, 12, 4, 12));
        JLabel dots = UI.label("●  ●  ●", 10f, false, Theme.BORDER_LIGHT);
        bar.add(dots, BorderLayout.WEST);
        bar.add(UI.label("attack-console — sentinel-rba", 11f, false, Theme.TEXT_MUTED), BorderLayout.EAST);
        consoleWrap.add(bar, BorderLayout.NORTH);
        consoleWrap.add(cs, BorderLayout.CENTER);
        consoleWrap.setPreferredSize(new Dimension(500, 360));

        JPanel body = UI.transparent(new BorderLayout(0, 14));
        body.add(top, BorderLayout.NORTH);
        body.add(consoleWrap, BorderLayout.CENTER);
        body.add(summary, BorderLayout.SOUTH);
        return UI.card("Monitor en vivo", "Respuesta del sistema a cada intento", body);
    }

    private static JLabel counterValue() {
        return UI.label("0", 24f, true, Theme.TEXT);
    }

    private JComponent counter(String title, JLabel value, Color c) {
        RoundedPanel p = new RoundedPanel(new BorderLayout(0, 2));
        p.setBackground(Theme.SURFACE);
        p.radius(12).border(Theme.alpha(c, 70));
        p.setBorder(UI.pad(10, 14, 10, 14));
        JLabel t = UI.label(title.toUpperCase(), 10f, true, c == Theme.TEXT_DIM ? Theme.TEXT_DIM : c);
        p.add(t, BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    private void select(Attack a) {
        selected = a;
        for (AttackCard c : cards) c.repaint();
        boolean single = a == Attack.BRUTE_FORCE || a == Attack.TAKEOVER;
        targetCombo.setEnabled(single);
        ipCombo.setEnabled(a != Attack.SPRAYING && a != Attack.TAKEOVER);
        switch (a) {
            case BRUTE_FORCE -> { deviceCombo.setSelectedItem(DeviceCatalog.CURL_BOT); ipCombo.setSelectedItem("91.214.124.20"); countSpinner.setValue(12); }
            case STUFFING -> { deviceCombo.setSelectedItem(DeviceCatalog.PYTHON_BOT); ipCombo.setSelectedItem("152.231.8.44"); countSpinner.setValue(12); }
            case SPRAYING -> { deviceCombo.setSelectedItem(DeviceCatalog.HEADLESS); countSpinner.setValue(12); }
            case TAKEOVER -> { deviceCombo.setSelectedItem(DeviceCatalog.WINDOWS_CHROME); targetCombo.setSelectedItem("franco"); countSpinner.setValue(6); }
        }
    }

    // =================================================================== ataque

    private List<Attempt> plan() {
        int n = (Integer) countSpinner.getValue();
        String target = String.valueOf(targetCombo.getEditor().getItem()).trim().toLowerCase();
        String ip = String.valueOf(ipCombo.getEditor().getItem()).trim();
        String device = String.valueOf(deviceCombo.getEditor().getItem()).trim();
        List<Attempt> list = new ArrayList<>();
        switch (selected) {
            case BRUTE_FORCE -> {
                String real = realPassword(target).orElse(null);
                for (int i = 0; i < n; i++) {
                    String pw = (real != null && i == Math.min(7, n - 1)) ? real : DICTIONARY[i % DICTIONARY.length];
                    list.add(new Attempt(target, pw, ip, device));
                }
            }
            case STUFFING -> {
                for (int i = 0; i < n; i++) {
                    String u = VICTIMS[i % VICTIMS.length];
                    String pw = u.equals("jperez") ? realPassword(u).orElse("Lima2026$") : u + "2024!";
                    list.add(new Attempt(u, pw, ip, device));
                }
            }
            case SPRAYING -> {
                for (int i = 0; i < n; i++) {
                    list.add(new Attempt(VICTIMS[i % VICTIMS.length], "Verano2026!", BOTNET[i % BOTNET.length], device));
                }
            }
            case TAKEOVER -> {
                String real = realPassword(target).orElse("Password123!");
                String[] ips = {"88.27.14.201", "81.2.69.160", "91.214.124.20", "103.21.244.9", "104.244.72.115",
                        "189.203.45.12", "200.48.11.7", "152.231.8.44"};
                for (int i = 0; i < n; i++) list.add(new Attempt(target, real, ips[i % ips.length], device));
            }
        }
        return list;
    }

    private Optional<String> realPassword(String user) {
        return SecuritySystem.DEMO_ACCOUNTS.stream().filter(d -> d.username().equals(user))
                .map(SecuritySystem.DemoAccount::password).findFirst();
    }

    private void launch() {
        if (worker != null && !worker.isDone()) return;
        String ip = String.valueOf(ipCombo.getEditor().getItem()).trim();
        if (ipCombo.isEnabled() && !NetworkDirectory.isValidIpv4(ip)) {
            Toast.show(this, "IP no válida", "Revisa la IP del atacante.", Theme.DANGER, Icons.Type.CROSS, 2500);
            return;
        }
        List<Attempt> attempts = plan();
        int delay = speed.getValue();
        nAttempts = nBlocked = nMfa = nLocked = nFailed = nSuccess = 0;
        nTotal = attempts.size();
        updateCounters();
        console.setText("");
        summary.setText(" ");
        start.setEnabled(false);
        stop.setEnabled(true);
        Attack attack = selected;

        AuditLogger.getInstance().alert(EventType.ATTACK_SIMULATION, "simulador", attempts.get(0).ip(),
                "Inicio: " + attack.title + " · " + nTotal + " intentos");
        log(">> Iniciando «" + attack.title + "» · " + nTotal + " intentos · pausa " + delay + " ms", attack.color, true);
        log("  " + attack.desc, Theme.TEXT_MUTED, false);
        log(String.format("%-8s %-3s %-9s %-11s %-15s %-3s %3s   %s", "hora", "#", "usuario", "clave", "ip", "pa", "rsg", "resultado"), Theme.TEXT_MUTED, true);

        worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                int i = 0;
                for (Attempt a : attempts) {
                    if (isCancelled()) break;
                    i++;
                    AuthResult r = sys.getAuth().login(a.user(), a.password().toCharArray(), a.ip(), a.device(), null);
                    if (r.status() == AuthStatus.MFA_REQUIRED && r.challenge() != null) {
                        sys.getAuth().cancelMfa(r.challenge().getId()); // el atacante no tiene el teléfono
                    }
                    publish(describe(i, a, r));
                    Thread.sleep(delay);
                }
                return null;
            }

            @Override
            protected void process(List<Line> chunks) {
                for (Line l : chunks) {
                    log(l.text(), l.color(), l.bold());
                    nAttempts++;
                    switch (l.status()) {
                        case BLOCKED_BY_RISK -> nBlocked++;
                        case MFA_REQUIRED -> nMfa++;
                        case ACCOUNT_LOCKED -> nLocked++;
                        case SUCCESS -> nSuccess++;
                        default -> nFailed++;
                    }
                }
                updateCounters();
            }

            @Override
            protected void done() {
                start.setEnabled(true);
                stop.setEnabled(false);
                boolean cancelled = isCancelled();
                int neutralized = nAttempts - nSuccess;
                String text = (cancelled ? "== Ataque detenido. " : "== Ataque finalizado. ") + neutralized + " de " + nAttempts
                        + " intentos neutralizados · " + nSuccess + " acceso(s) del atacante.";
                Color col = nSuccess == 0 ? Theme.SUCCESS : Theme.DANGER;
                log(text, col, true);
                summary.setIcon(Icons.of(nSuccess == 0 ? Icons.Type.SHIELD : Icons.Type.WARNING, 18, col));
                summary.setText(nSuccess == 0 ? "El motor RBA protegió todas las cuentas." : "El atacante logró " + nSuccess
                        + " acceso(s): revisa los umbrales en Configuración.");
                summary.setForeground(col);
                AuditLogger.getInstance().alert(EventType.ATTACK_SIMULATION, "simulador", "-", "Fin: " + attack.title
                        + " · " + neutralized + "/" + nAttempts + " neutralizados");
            }
        };
        worker.execute();
    }

    private Line describe(int i, Attempt a, AuthResult r) {
        String time = LocalTime.now().format(HMS);
        int score = r.assessment() == null ? 0 : r.assessment().score();
        IpInfo info = NetworkDirectory.lookup(a.ip());
        String outcome = switch (r.status()) {
            case SUCCESS -> "ACCESO CONCEDIDO (!)";
            case MFA_REQUIRED -> "DETENIDO POR MFA";
            case BLOCKED_BY_RISK -> "BLOQUEADO POR RBA";
            case ACCOUNT_LOCKED -> "CUENTA BLOQUEADA";
            default -> "clave inválida";
        };
        Color c = switch (r.status()) {
            case SUCCESS -> Theme.SUCCESS;
            case MFA_REQUIRED -> Theme.WARNING;
            case BLOCKED_BY_RISK -> Theme.DANGER;
            case ACCOUNT_LOCKED -> Theme.CRITICAL;
            default -> Theme.TEXT_DIM;
        };
        String text = String.format("%s #%02d %-9s %-11s %-15s %-3s %3d → %s", time, i, a.user(),
                mask(a.password()), a.ip(), info.location().countryCode(), score, outcome);
        return new Line(text, c, r.status() == AuthStatus.SUCCESS, r.status());
    }

    private static String mask(String pw) {
        if (pw.length() <= 3) return "***";
        return pw.substring(0, 2) + "*".repeat(Math.min(8, pw.length() - 3)) + pw.charAt(pw.length() - 1);
    }

    private void updateCounters() {
        cAttempts.setText(nAttempts + "/" + nTotal);
        cBlocked.setText(String.valueOf(nBlocked));
        cMfa.setText(String.valueOf(nMfa));
        cLocked.setText(String.valueOf(nLocked));
        cFailed.setText(String.valueOf(nFailed));
        cSuccess.setText(String.valueOf(nSuccess));
        cSuccess.setForeground(nSuccess > 0 ? Theme.DANGER : Theme.TEXT);
        progress.set(nTotal == 0 ? 0 : (double) nAttempts / nTotal, nAttempts - nSuccess, nAttempts);
    }

    private void log(String text, Color color, boolean bold) {
        StyledDocument doc = console.getStyledDocument();
        SimpleAttributeSet a = new SimpleAttributeSet();
        StyleConstants.setForeground(a, color);
        StyleConstants.setBold(a, bold);
        StyleConstants.setFontFamily(a, Theme.MONO_FAMILY);
        StyleConstants.setFontSize(a, 12);
        try {
            doc.insertString(doc.getLength(), text + "\n", a);
            if (doc.getLength() > 200_000) doc.remove(0, 50_000);
        } catch (BadLocationException ignored) {
        }
        console.setCaretPosition(doc.getLength());
    }

    @Override
    public void refresh() {
        Object cur = targetCombo.getEditor().getItem();
        List<String> names = sys.getUsers().findAll().stream().map(User::getUsername).toList();
        if (names.size() != targetCombo.getItemCount()) {
            targetCombo.removeAllItems();
            names.forEach(targetCombo::addItem);
            targetCombo.setSelectedItem(cur);
        }
    }

    // =================================================================== componentes internos

    /** Tarjeta seleccionable para cada tipo de ataque. */
    private class AttackCard extends RoundedPanel {
        private final Attack attack;
        private boolean hover;

        AttackCard(Attack a) {
            super(new BorderLayout(0, 6));
            this.attack = a;
            setBackground(Theme.SURFACE);
            radius(14);
            setBorder(UI.pad(12, 12, 12, 12));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            JLabel t = UI.label(a.title, 13f, true, Theme.TEXT);
            t.setIcon(Icons.of(a.icon, 18, a.color));
            t.setIconTextGap(8);
            add(t, BorderLayout.NORTH);
            JLabel d = UI.label("<html>" + a.desc + "</html>", 11.5f, false, Theme.TEXT_DIM);
            d.setVerticalAlignment(JLabel.TOP);
            add(d, BorderLayout.CENTER);
            setPreferredSize(new Dimension(180, 104));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { select(attack); }
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            boolean sel = selected == attack;
            setBackground(sel ? Theme.mix(Theme.SURFACE, attack.color, 0.12) : hover ? Theme.CARD_HOVER : Theme.SURFACE);
            border(sel ? attack.color : hover ? Theme.BORDER_LIGHT : Theme.BORDER);
            super.paintComponent(g);
        }
    }

    /** Anillo de progreso con el porcentaje de intentos neutralizados. */
    private static class ProgressRing extends JComponent {
        private double fraction;
        private int neutralized, done;

        void set(double f, int neutralized, int done) {
            this.fraction = f;
            this.neutralized = neutralized;
            this.done = done;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.hints(g);
            int s = Math.min(getWidth(), getHeight()) - 12;
            int x = (getWidth() - s) / 2, y = (getHeight() - s) / 2;
            g.setStroke(new java.awt.BasicStroke(11f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            g.setColor(Theme.INPUT);
            g.drawOval(x, y, s, s);
            Color c = done > 0 && neutralized < done ? Theme.DANGER : Theme.SUCCESS;
            if (fraction > 0) {
                g.setColor(c);
                g.draw(new java.awt.geom.Arc2D.Double(x, y, s, s, 90, -360 * fraction, java.awt.geom.Arc2D.OPEN));
            }
            String pct = done == 0 ? "--" : Math.round(100.0 * neutralized / done) + "%";
            g.setFont(Theme.bold(24f));
            int w = g.getFontMetrics().stringWidth(pct);
            g.setColor(Theme.TEXT);
            g.drawString(pct, getWidth() / 2 - w / 2, getHeight() / 2 + 4);
            g.setFont(Theme.font(10.5f));
            String sub = "neutralizado";
            g.setColor(Theme.TEXT_MUTED);
            g.drawString(sub, getWidth() / 2 - g.getFontMetrics().stringWidth(sub) / 2, getHeight() / 2 + 20);
            g.setColor(Theme.alpha(c, 30));
            g.fill(new RoundRectangle2D.Double(0, 0, 0, 0, 0, 0));
            g.dispose();
        }
    }
}
