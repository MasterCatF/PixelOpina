package rba.ui;

import rba.audit.AuditLogger;
import rba.model.LogLevel;
import rba.service.AuthStats;
import rba.service.SecuritySystem;
import rba.ui.components.Icons;
import rba.ui.components.Logo;
import rba.ui.components.RoundedPanel;
import rba.ui.components.UI;
import rba.ui.panels.AttackSimulatorPanel;
import rba.ui.panels.AuditPanel;
import rba.ui.panels.CryptoLabPanel;
import rba.ui.panels.DashboardPanel;
import rba.ui.panels.LoginSimulatorPanel;
import rba.ui.panels.Refreshable;
import rba.ui.panels.SessionsPanel;
import rba.ui.panels.SettingsPanel;
import rba.ui.panels.UsersPanel;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/** Ventana principal: barra lateral de navegación, área de contenido y barra de estado. */
public class MainFrame extends JFrame {

    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("EEE dd/MM/yyyy  HH:mm:ss", Locale.forLanguageTag("es-ES"));

    private final SecuritySystem sys;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, Refreshable> panels = new LinkedHashMap<>();
    private final List<NavItem> navItems = new ArrayList<>();
    private String current;

    private final JLabel clock = UI.label("", 12f, false, Theme.TEXT_DIM);
    private final JLabel stUsers = UI.label("", 12f, false, Theme.TEXT_DIM);
    private final JLabel stSessions = UI.label("", 12f, false, Theme.TEXT_DIM);
    private final JLabel stEvents = UI.label("", 12f, false, Theme.TEXT_DIM);
    private final JLabel threat = UI.label("", 12.5f, true, Theme.SUCCESS);
    private final JLabel engineInfo = UI.label("", 11f, false, Theme.TEXT_MUTED);
    private final PulseDot pulse = new PulseDot();
    private final AtomicInteger alertCount = new AtomicInteger();
    private final Timer refreshCoalescer;

    public MainFrame(SecuritySystem sys) {
        super("Sentinel RBA · Simulador de Autenticación Basada en Riesgo");
        this.sys = sys;
        setIconImages(List.of(Logo.image(16), Logo.image(32), Logo.image(64), Logo.image(128)));
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        java.awt.Rectangle screen = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setMinimumSize(new Dimension(Math.min(1100, screen.width), Math.min(660, screen.height)));
        setSize(Math.min(1500, screen.width - 40), Math.min(940, screen.height - 40));
        setLocationRelativeTo(null);
        setExtendedState(MAXIMIZED_BOTH);

        JPanel root = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setPaint(new GradientPaint(0, 0, Theme.BG, getWidth(), getHeight(), new Color(0x0C1426)));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.dispose();
            }
        };
        setContentPane(root);

        content.setOpaque(false);
        addPanel("login", "Simulador de login", Icons.Type.KEY, () -> new LoginSimulatorPanel(sys));
        addPanel("dashboard", "Panel de control", Icons.Type.DASHBOARD, () -> new DashboardPanel(sys));
        addPanel("attacks", "Simulador de ataques", Icons.Type.BOLT, () -> new AttackSimulatorPanel(sys));
        addPanel("users", "Usuarios", Icons.Type.USERS, () -> new UsersPanel(sys));
        addPanel("sessions", "Sesiones", Icons.Type.CLOCK, () -> new SessionsPanel(sys));
        addPanel("audit", "Auditoría", Icons.Type.LIST, () -> new AuditPanel(sys));
        addPanel("lab", "Laboratorio cripto", Icons.Type.FLASK, CryptoLabPanel::new);
        addPanel("settings", "Configuración", Icons.Type.GEAR, () -> new SettingsPanel(sys));

        root.add(buildSidebar(), BorderLayout.WEST);
        root.add(content, BorderLayout.CENTER);
        root.add(buildStatusBar(), BorderLayout.SOUTH);

        // atajos Ctrl+1..8
        int i = 1;
        for (String key : panels.keySet()) {
            String k = key;
            getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                    .put(KeyStroke.getKeyStroke("control " + i), "nav-" + k);
            getRootPane().getActionMap().put("nav-" + k, new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) { navigate(k); }
            });
            i++;
        }

        // refresco agrupado ante eventos de auditoría (patrón Observer)
        refreshCoalescer = new Timer(200, e -> refreshCurrent());
        refreshCoalescer.setRepeats(false);
        AuditLogger.getInstance().addListener(ev -> {
            if (ev.level() != LogLevel.INFO) alertCount.incrementAndGet();
            SwingUtilities.invokeLater(refreshCoalescer::restart);
        });

        // reloj y purga de sesiones
        new Timer(1000, e -> {
            sys.getSessions().purgeExpired();
            updateStatus();
            Refreshable r = panels.get(current);
            if (r != null) r.tick();
        }).start();

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                AuditLogger.getInstance().info(rba.model.EventType.SYSTEM_STOP, "system", "127.0.0.1",
                        "Cierre de la aplicación · " + sys.getSessions().count() + " sesión(es) activas descartadas");
                AuditLogger.getInstance().close();
                dispose();
                System.exit(0);
            }
        });

        navigate("login");
        updateStatus();
    }

    private void addPanel(String key, String title, Icons.Type icon, Supplier<JPanel> factory) {
        JPanel p = factory.get();
        content.add(p, key);
        panels.put(key, (Refreshable) p);
        navItems.add(new NavItem(key, title, icon));
    }

    private void navigate(String key) {
        current = key;
        cards.show(content, key);
        for (NavItem n : navItems) n.repaint();
        Refreshable r = panels.get(key);
        if (r != null) r.refresh();
        if (key.equals("audit")) alertCount.set(0);
    }

    private void refreshCurrent() {
        Refreshable r = panels.get(current);
        if (r != null) r.refresh();
        updateStatus();
    }

    // =================================================================== barra lateral

    private JComponent buildSidebar() {
        JPanel side = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setPaint(new GradientPaint(0, 0, Theme.SIDEBAR, 0, getHeight(), new Color(0x0A1222)));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(Theme.BORDER);
                g.fillRect(getWidth() - 1, 0, 1, getHeight());
                g.dispose();
            }
        };
        side.setPreferredSize(new Dimension(256, 100));
        side.setBorder(UI.pad(22, 16, 16, 16));

        JPanel brand = UI.transparent(new BorderLayout(12, 0));
        brand.add(new Logo(44), BorderLayout.WEST);
        JPanel bt = UI.vbox();
        bt.add(UI.label("SENTINEL", 19f, true, Theme.TEXT));
        bt.add(UI.label("Risk-Based Authentication", 11f, false, Theme.CYAN));
        brand.add(bt, BorderLayout.CENTER);
        brand.setBorder(UI.pad(0, 6, 22, 0));
        side.add(brand, BorderLayout.NORTH);

        JPanel nav = UI.vbox();
        nav.add(section("PRINCIPAL"));
        nav.add(navItems.get(0));
        nav.add(navItems.get(1));
        nav.add(navItems.get(2));
        nav.add(section("GESTIÓN"));
        nav.add(navItems.get(3));
        nav.add(navItems.get(4));
        nav.add(navItems.get(5));
        nav.add(section("HERRAMIENTAS"));
        nav.add(navItems.get(6));
        nav.add(navItems.get(7));
        JPanel navWrap = UI.transparent(new BorderLayout());
        navWrap.add(nav, BorderLayout.NORTH);
        side.add(navWrap, BorderLayout.CENTER);

        RoundedPanel engine = new RoundedPanel(new BorderLayout(0, 6));
        engine.setBackground(Theme.SURFACE);
        engine.radius(14).border(Theme.BORDER);
        engine.setBorder(UI.pad(12, 14, 12, 14));
        JPanel row = UI.transparent(new BorderLayout(8, 0));
        pulse.setPreferredSize(new Dimension(14, 14));
        JPanel pw = UI.transparent(new BorderLayout());
        pw.add(pulse, BorderLayout.CENTER);
        row.add(pw, BorderLayout.WEST);
        row.add(UI.label("Motor RBA activo", 12.5f, true, Theme.TEXT), BorderLayout.CENTER);
        engine.add(row, BorderLayout.NORTH);
        JPanel info = UI.vbox();
        info.add(engineInfo);
        info.add(UI.vgap(4));
        info.add(threat);
        engine.add(info, BorderLayout.CENTER);
        side.add(engine, BorderLayout.SOUTH);
        return side;
    }

    private JComponent section(String text) {
        JLabel l = UI.label(text, 10f, true, Theme.TEXT_MUTED);
        l.setBorder(UI.pad(14, 12, 6, 0));
        l.setAlignmentX(0f);
        return l;
    }

    // =================================================================== barra de estado

    private JComponent buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.SIDEBAR);
        bar.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                UI.pad(6, 16, 6, 16)));
        JPanel left = UI.transparent(new FlowLayout(FlowLayout.LEFT, 18, 0));
        stUsers.setIcon(Icons.of(Icons.Type.USERS, 13, Theme.TEXT_DIM));
        stSessions.setIcon(Icons.of(Icons.Type.CLOCK, 13, Theme.TEXT_DIM));
        stEvents.setIcon(Icons.of(Icons.Type.LIST, 13, Theme.TEXT_DIM));
        left.add(stUsers);
        left.add(stSessions);
        left.add(stEvents);
        JLabel log = UI.label("logs/" + AuditLogger.getInstance().getCurrentLogFile().getFileName(), 11.5f, false, Theme.TEXT_MUTED);
        log.setToolTipText(AuditLogger.getInstance().getCurrentLogFile().toString());
        log.setIcon(Icons.of(Icons.Type.FOLDER, 13, Theme.TEXT_MUTED));
        left.add(log);
        JPanel right = UI.transparent(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        clock.setIcon(Icons.of(Icons.Type.CLOCK, 13, Theme.TEXT_DIM));
        right.add(UI.label("Ctrl+1…8 para navegar", 11.5f, false, Theme.TEXT_MUTED));
        right.add(clock);
        bar.add(left, BorderLayout.CENTER);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private void updateStatus() {
        String c = LocalDateTime.now().format(CLOCK);
        clock.setText(Character.toUpperCase(c.charAt(0)) + c.substring(1));
        stUsers.setText(sys.getUsers().findAll().size() + " usuarios");
        stSessions.setText(sys.getSessions().count() + " sesiones");
        stEvents.setText(AuditLogger.getInstance().getEvents().size() + " eventos");
        engineInfo.setText(sys.getEngine().getRules().size() + " reglas · MFA ≥ " + sys.getConfig().getMfaThreshold()
                + " · bloqueo ≥ " + sys.getConfig().getBlockThreshold());

        AuthStats.Snapshot s = sys.getAuth().getStats();
        List<Integer> recent = s.recentScores();
        int n = Math.min(8, recent.size());
        double avg = 0;
        for (int i = recent.size() - n; i < recent.size(); i++) avg += recent.get(i);
        avg = n == 0 ? 0 : avg / n;
        String lvl;
        Color col;
        if (avg < 25) { lvl = "Bajo"; col = Theme.SUCCESS; }
        else if (avg < 50) { lvl = "Moderado"; col = Theme.WARNING; }
        else if (avg < 75) { lvl = "Elevado"; col = Theme.DANGER; }
        else { lvl = "Crítico"; col = Theme.CRITICAL; }
        threat.setText("Nivel de amenaza: " + lvl);
        threat.setForeground(col);
        pulse.color = col;
        for (NavItem it : navItems) it.repaint();
    }

    // =================================================================== componentes internos

    /** Elemento de navegación de la barra lateral. */
    private class NavItem extends JComponent {
        private final String key;
        private final String title;
        private final Icons.Type icon;
        private boolean hover;

        NavItem(String key, String title, Icons.Type icon) {
            this.key = key;
            this.title = title;
            this.icon = icon;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(220, 42));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setAlignmentX(0f);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { navigate(key); }
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        private String badge() {
            return switch (key) {
                case "sessions" -> {
                    int n = sys.getSessions().count();
                    yield n > 0 ? String.valueOf(n) : null;
                }
                case "audit" -> {
                    int n = alertCount.get();
                    yield n > 0 && !"audit".equals(current) ? (n > 99 ? "99+" : String.valueOf(n)) : null;
                }
                default -> null;
            };
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.hints(g);
            boolean sel = key.equals(current);
            int w = getWidth(), h = getHeight() - 4;
            if (sel) {
                g.setPaint(new GradientPaint(0, 0, Theme.alpha(Theme.ACCENT, 70), w, 0, Theme.alpha(Theme.ACCENT, 15)));
                g.fill(new RoundRectangle2D.Double(0, 2, w, h, 12, 12));
                g.setColor(Theme.ACCENT);
                g.fill(new RoundRectangle2D.Double(0, 10, 4, h - 16, 4, 4));
            } else if (hover) {
                g.setColor(Theme.alpha(Theme.CARD_HOVER, 200));
                g.fill(new RoundRectangle2D.Double(0, 2, w, h, 12, 12));
            }
            Color fg = sel ? Color.WHITE : hover ? Theme.TEXT : Theme.TEXT_DIM;
            Icons.of(icon, 18, sel ? Theme.CYAN : fg).paintIcon(this, g, 16, 2 + (h - 18) / 2);
            g.setFont(sel ? Theme.bold(13.5f) : Theme.font(13.5f));
            g.setColor(fg);
            g.drawString(title, 46, 2 + h / 2 + g.getFontMetrics().getAscent() / 2 - 2);
            String b = badge();
            if (b != null) {
                g.setFont(Theme.bold(10.5f));
                int bw = Math.max(20, g.getFontMetrics().stringWidth(b) + 12);
                int bx = w - bw - 10, by = 2 + (h - 20) / 2;
                Color bc = key.equals("audit") ? Theme.DANGER : Theme.ACCENT;
                g.setColor(bc);
                g.fill(new RoundRectangle2D.Double(bx, by, bw, 20, 20, 20));
                g.setColor(Color.WHITE);
                g.drawString(b, bx + (bw - g.getFontMetrics().stringWidth(b)) / 2, by + 14);
            }
            g.dispose();
        }
    }

    /** Punto de estado con animación de pulso. */
    private static class PulseDot extends JComponent {
        Color color = Theme.SUCCESS;
        private float phase;

        PulseDot() {
            new Timer(50, e -> {
                phase = (phase + 0.05f) % 1f;
                repaint();
            }).start();
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.hints(g);
            double cx = getWidth() / 2.0, cy = getHeight() / 2.0;
            double r = 3 + phase * 5;
            g.setColor(Theme.alpha(color, (int) (120 * (1 - phase))));
            g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
            g.setColor(color);
            g.fill(new Ellipse2D.Double(cx - 3.5, cy - 3.5, 7, 7));
            g.dispose();
        }
    }
}
