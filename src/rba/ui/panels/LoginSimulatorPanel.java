package rba.ui.panels;

import rba.model.AuthResult;
import rba.model.AuthStatus;
import rba.model.Decision;
import rba.model.IpInfo;
import rba.model.NetworkType;
import rba.model.RiskAssessment;
import rba.model.RiskFactor;
import rba.model.RiskLevel;
import rba.risk.BehaviorProfile;
import rba.risk.DeviceCatalog;
import rba.risk.NetworkDirectory;
import rba.service.AuthenticationService;
import rba.service.SecuritySystem;
import rba.ui.Theme;
import rba.ui.components.Badge;
import rba.ui.components.ColumnsLayout;
import rba.ui.components.FactorRow;
import rba.ui.components.Icons;
import rba.ui.components.ModernButton;
import rba.ui.components.PipelineView;
import rba.ui.components.PipelineView.State;
import rba.ui.components.RiskGauge;
import rba.ui.components.RoundedPanel;
import rba.ui.components.Toast;
import rba.ui.components.UI;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;

/** Pantalla principal: simula intentos de inicio de sesión con contexto configurable. */
public class LoginSimulatorPanel extends JPanel implements Refreshable {

    private static final DateTimeFormatter HMS = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final SecuritySystem sys;
    private final AuthenticationService auth;

    // formulario
    private final JTextField userField = UI.textField(18);
    private final JPasswordField passField = UI.passwordField(18);
    private final JComboBox<String> ipCombo;
    private final JComboBox<String> deviceCombo;
    private final JRadioButton realTime = new JRadioButton("Hora real");
    private final JRadioButton simTime = new JRadioButton("Simular hora");
    private final JSpinner timeSpinner;
    private final JPanel ipInfoPanel = UI.transparent(new FlowLayout(FlowLayout.LEFT, 6, 4));

    // resultado
    private final RiskGauge gauge = new RiskGauge();
    private final JLabel statusTitle = UI.label("Esperando un intento…", 20f, true, Theme.TEXT_DIM);
    private final JTextArea statusMsg = UI.paragraph(
            "Completa el formulario o elige un escenario rápido. El motor evaluará la IP, la ubicación, "
                    + "el dispositivo, la hora y el historial antes de verificar la contraseña.", Theme.TEXT_DIM, 13f);
    private final JPanel chips = UI.transparent(new FlowLayout(FlowLayout.LEFT, 6, 4));
    private final JLabel sessionLabel = UI.label(" ", 12f, false, Theme.TEXT_MUTED);
    private final PipelineView pipeline = new PipelineView("Contexto", "Análisis de riesgo", "Credenciales", "Decisión", "Sesión");
    private final JPanel factorList = UI.vbox();
    private final JLabel factorTotal = UI.label(" ", 12f, true, Theme.TEXT_DIM);
    private final JLabel statusIcon = new JLabel();
    private final RoundedPanel resultCard;

    public LoginSimulatorPanel(SecuritySystem sys) {
        super(new BorderLayout());
        this.sys = sys;
        this.auth = sys.getAuth();
        setOpaque(false);

        // ------------------------------------------------------------- combos
        String[] ips = NetworkDirectory.presets().stream().map(IpInfo::ip).toArray(String[]::new);
        ipCombo = new JComboBox<>(ips);
        ipCombo.setEditable(true);
        UI.styleCombo(ipCombo);
        ipCombo.setRenderer(new IpRenderer());
        deviceCombo = new JComboBox<>(DeviceCatalog.ALL.toArray(new String[0]));
        deviceCombo.setEditable(true);
        UI.styleCombo(deviceCombo);

        SpinnerDateModel model = new SpinnerDateModel(new Date(), null, null, Calendar.MINUTE);
        timeSpinner = new JSpinner(model);
        timeSpinner.setEditor(new JSpinner.DateEditor(timeSpinner, "HH:mm"));
        UI.styleSpinner(timeSpinner);
        setSpinnerTime(LocalTime.of(3, 17));

        // ------------------------------------------------------------- layout
        JPanel content = UI.transparent(new BorderLayout(0, 16));
        content.add(UI.pageHeader("Simulador de inicio de sesión",
                "Cada intento pasa por el motor de riesgo antes de comprobar la contraseña (SHA-256 + salt)",
                demoAccountsButton()), BorderLayout.NORTH);

        JComponent form = buildForm();
        resultCard = buildResult();
        JPanel right = UI.transparent(new BorderLayout(0, 14));
        right.add(buildScenarios(), BorderLayout.NORTH);
        right.add(resultCard, BorderLayout.CENTER);
        JPanel main = UI.transparent(new ColumnsLayout(16, 400, 1.0));
        main.add(form);
        main.add(right);
        content.add(main, BorderLayout.CENTER);
        content.setBorder(UI.pad(20, 26, 20, 26));

        add(UI.page(content), BorderLayout.CENTER);

        // ------------------------------------------------------------- eventos
        ButtonGroup bg = new ButtonGroup();
        bg.add(realTime);
        bg.add(simTime);
        realTime.setSelected(true);
        timeSpinner.setEnabled(false);
        realTime.addActionListener(e -> timeSpinner.setEnabled(false));
        simTime.addActionListener(e -> timeSpinner.setEnabled(true));
        ipCombo.addActionListener(e -> updateIpInfo());
        if (ipCombo.getEditor().getEditorComponent() instanceof JTextField tf) {
            tf.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e) { SwingUtilities.invokeLater(() -> updateIpInfo()); }
                public void removeUpdate(DocumentEvent e) { SwingUtilities.invokeLater(() -> updateIpInfo()); }
                public void changedUpdate(DocumentEvent e) { }
            });
        }
        userField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { updateIpInfo(); }
            public void removeUpdate(DocumentEvent e) { updateIpInfo(); }
            public void changedUpdate(DocumentEvent e) { }
        });
        userField.addActionListener(e -> passField.requestFocusInWindow());
        passField.addActionListener(e -> doLogin());

        userField.setText("franco");
        passField.setText("Franco2026!");
        updateIpInfo();
    }

    // =================================================================== construcción

    private JComponent demoAccountsButton() {
        ModernButton b = new ModernButton("Cuentas demo", Icons.Type.USERS, ModernButton.Style.SECONDARY);
        b.addActionListener(e -> {
            JPopupMenu menu = new JPopupMenu();
            for (SecuritySystem.DemoAccount d : SecuritySystem.DEMO_ACCOUNTS) {
                JMenuItem it = new JMenuItem("<html><b>" + d.username() + "</b> &nbsp;<span style='color:#22D3EE'>"
                        + d.password() + "</span><br><span style='color:#9AA8C0'>" + d.role().getDisplayName()
                        + " · " + d.note() + "</span></html>");
                it.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
                it.addActionListener(ev -> {
                    userField.setText(d.username());
                    passField.setText(d.password());
                });
                menu.add(it);
            }
            menu.show(b, 0, b.getHeight() + 4);
        });
        return b;
    }

    private JComponent buildForm() {
        JPanel body = UI.vbox();

        body.add(UI.field("Usuario", withIcon(userField, Icons.Type.USER)));
        body.add(UI.vgap(12));

        ModernButton eye = new ModernButton("", Icons.Type.EYE, ModernButton.Style.GHOST);
        eye.setPreferredSize(new Dimension(44, 38));
        eye.setToolTipText("Mostrar / ocultar contraseña");
        eye.addActionListener(e -> {
            boolean hidden = passField.getEchoChar() != 0;
            passField.setEchoChar(hidden ? (char) 0 : '●');
            eye.setIconType(hidden ? Icons.Type.EYE_OFF : Icons.Type.EYE);
        });
        JPanel passRow = UI.transparent(new BorderLayout(8, 0));
        passRow.add(withIcon(passField, Icons.Type.LOCK), BorderLayout.CENTER);
        passRow.add(eye, BorderLayout.EAST);
        body.add(UI.field("Contraseña", passRow));
        body.add(UI.vgap(16));

        JPanel ctxTitle = UI.transparent(new BorderLayout());
        JLabel ct = UI.label("Contexto simulado del intento", 13f, true, Theme.CYAN);
        ct.setIcon(Icons.of(Icons.Type.GLOBE, 16, Theme.CYAN));
        ct.setIconTextGap(8);
        ctxTitle.add(ct, BorderLayout.WEST);
        ctxTitle.setAlignmentX(0f);
        ctxTitle.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        body.add(UI.separator());
        body.add(ctxTitle);
        body.add(UI.vgap(10));

        body.add(UI.field("Dirección IP de origen", ipCombo));
        ipInfoPanel.setAlignmentX(0f);
        ipInfoPanel.setBorder(UI.pad(2, -6, 0, 0));
        body.add(ipInfoPanel);
        body.add(UI.vgap(10));
        body.add(UI.field("Dispositivo / agente de usuario", deviceCombo));
        body.add(UI.vgap(12));

        styleRadio(realTime);
        styleRadio(simTime);
        JPanel timeRow = UI.transparent(new BorderLayout(10, 0));
        JPanel radios = UI.transparent(new GridLayout(1, 2, 4, 0));
        radios.add(realTime);
        radios.add(simTime);
        timeRow.add(radios, BorderLayout.CENTER);
        timeSpinner.setPreferredSize(new Dimension(96, 36));
        timeRow.add(timeSpinner, BorderLayout.EAST);
        body.add(UI.field("Hora del intento", timeRow));
        body.add(UI.vgap(20));

        ModernButton login = new ModernButton("Iniciar sesión", Icons.Type.KEY, ModernButton.Style.PRIMARY);
        login.setFont(Theme.bold(14f));
        login.setPreferredSize(new Dimension(200, 44));
        login.addActionListener(e -> doLogin());
        ModernButton clear = new ModernButton("Limpiar", Icons.Type.REFRESH, ModernButton.Style.GHOST);
        clear.addActionListener(e -> clearResult());
        JPanel buttons = UI.transparent(new BorderLayout(10, 0));
        buttons.add(login, BorderLayout.CENTER);
        buttons.add(clear, BorderLayout.EAST);
        buttons.setAlignmentX(0f);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        body.add(buttons);

        JPanel wrap = UI.transparent(new BorderLayout());
        wrap.add(body, BorderLayout.NORTH);
        RoundedPanel card = UI.card("Intento de inicio de sesión", "Credenciales + señales de contexto", wrap);
        card.accent(Theme.ACCENT);
        return card;
    }

    /** Añade un icono dentro del borde del campo. */
    private JComponent withIcon(JComponent field, Icons.Type icon) {
        javax.swing.border.Border base = field.getBorder();
        Icons ic = Icons.of(icon, 16, Theme.TEXT_MUTED);
        field.setBorder(new javax.swing.border.AbstractBorder() {
            @Override
            public void paintBorder(Component c, java.awt.Graphics g, int x, int y, int w, int h) {
                base.paintBorder(c, g, x, y, w, h);
                ic.paintIcon(c, g, x + 12, y + (h - 16) / 2);
            }

            @Override
            public Insets getBorderInsets(Component c) {
                Insets i = base.getBorderInsets(c);
                return new Insets(i.top, i.left + 24, i.bottom, i.right);
            }
        });
        field.setPreferredSize(new Dimension(field.getPreferredSize().width, 40));
        return field;
    }

    private void styleRadio(JRadioButton r) {
        r.setOpaque(false);
        r.setForeground(Theme.TEXT);
        r.setFont(Theme.font(13f));
        r.setFocusPainted(false);
    }

    private JComponent buildScenarios() {
        JPanel grid = UI.transparent(new GridLayout(2, 4, 8, 8));
        grid.add(scenario("Acceso legítimo", "Casa · 10:15", Theme.SUCCESS, Icons.Type.CHECK,
                () -> run("franco", "Franco2026!", "190.12.45.10", DeviceCatalog.WINDOWS_CHROME, LocalTime.of(10, 15))));
        grid.add(scenario("Horario nocturno", "03:17 → MFA", Theme.WARNING, Icons.Type.CLOCK,
                () -> run("franco", "Franco2026!", "190.12.45.10", DeviceCatalog.WINDOWS_CHROME, LocalTime.of(3, 17))));
        grid.add(scenario("Clave errónea", "Suma un fallo", Theme.DANGER, Icons.Type.CROSS,
                () -> run("franco", "franco123", "190.12.45.10", DeviceCatalog.WINDOWS_CHROME, null)));
        grid.add(scenario("Viaje imposible", "Lima → Madrid", Theme.CRITICAL, Icons.Type.GLOBE,
                this::impossibleTravel));
        grid.add(scenario("IP en lista negra", "Nodo de salida Tor", Theme.CRITICAL, Icons.Type.WARNING,
                () -> run("franco", "Franco2026!", "185.220.101.4", DeviceCatalog.WINDOWS_CHROME, null)));
        grid.add(scenario("Bot automatizado", "Script en AWS", Theme.DANGER, Icons.Type.BOLT,
                () -> run("maria", "Maria#Segura9", "104.244.72.115", DeviceCatalog.PYTHON_BOT, null)));
        grid.add(scenario("Red corporativa", "Admin · confiable", Theme.CYAN, Icons.Type.SHIELD,
                () -> run("admin", "Admin#2026", "10.20.0.15", DeviceCatalog.WINDOWS_EDGE, LocalTime.of(11, 0))));
        grid.add(scenario("Sin historial", "Primer acceso", Theme.PURPLE, Icons.Type.USER,
                () -> run("invitado", "Invitado*123", "179.6.22.140", DeviceCatalog.IPHONE, null)));
        RoundedPanel card = UI.card(null, null, grid);
        JLabel t = UI.label("Escenarios rápidos", 13.5f, true, Theme.TEXT);
        t.setIcon(Icons.of(Icons.Type.PLAY, 13, Theme.CYAN));
        t.setIconTextGap(8);
        JPanel head = UI.transparent(new BorderLayout(10, 0));
        head.add(t, BorderLayout.WEST);
        head.add(UI.muted("Rellenan el formulario y lanzan el intento automáticamente"), BorderLayout.CENTER);
        card.add(head, BorderLayout.NORTH);
        ((BorderLayout) card.getLayout()).setVgap(10);
        card.setBorder(UI.pad(12, 14, 14, 14));
        return card;
    }

    private JComponent scenario(String title, String sub, Color color, Icons.Type icon, Runnable action) {
        ModernButton b = new ModernButton("<html><nobr><b>" + title + "</b></nobr><br><nobr><span style='color:#9AA8C0'>"
                + sub + "</span></nobr></html>", icon, ModernButton.Style.GHOST);
        b.setIcon(Icons.of(icon, 18, color));
        b.setHorizontalAlignment(ModernButton.LEFT);
        b.setFont(Theme.font(12.5f));
        b.setIconTextGap(10);
        b.setPreferredSize(new Dimension(150, 46));
        b.addActionListener(e -> action.run());
        return b;
    }

    private RoundedPanel buildResult() {
        // fila superior: gauge + estado
        JPanel top = UI.transparent(new BorderLayout(18, 0));
        gauge.setPreferredSize(new Dimension(270, 168));
        top.add(gauge, BorderLayout.WEST);

        JPanel status = UI.vbox();
        JPanel titleRow = UI.transparent(new BorderLayout(10, 0));
        statusIcon.setIcon(Icons.of(Icons.Type.SHIELD, 26, Theme.TEXT_MUTED));
        titleRow.add(statusIcon, BorderLayout.WEST);
        titleRow.add(statusTitle, BorderLayout.CENTER);
        titleRow.setAlignmentX(0f);
        titleRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        status.add(UI.vgap(10));
        status.add(titleRow);
        status.add(UI.vgap(8));
        statusMsg.setAlignmentX(0f);
        status.add(statusMsg);
        status.add(UI.vgap(8));
        chips.setAlignmentX(0f);
        chips.setBorder(UI.pad(0, -6, 0, 0));
        status.add(chips);
        sessionLabel.setAlignmentX(0f);
        sessionLabel.setFont(Theme.mono(11.5f));
        status.add(UI.vgap(4));
        status.add(sessionLabel);
        top.add(status, BorderLayout.CENTER);

        JPanel factorsHead = UI.transparent(new BorderLayout());
        JLabel fh = UI.label("Factores de riesgo detectados", 13.5f, true, Theme.TEXT);
        factorsHead.add(fh, BorderLayout.WEST);
        factorsHead.add(factorTotal, BorderLayout.EAST);

        factorList.setBorder(UI.pad(0, 0, 0, 6));
        JScrollPane fs = UI.vscroll(factorList);
        fs.setPreferredSize(new Dimension(400, 150));

        JPanel lower = UI.transparent(new BorderLayout(0, 8));
        lower.add(factorsHead, BorderLayout.NORTH);
        lower.add(fs, BorderLayout.CENTER);

        JPanel body = UI.transparent(new BorderLayout(0, 14));
        JPanel upper = UI.transparent(new BorderLayout(0, 10));
        upper.add(top, BorderLayout.CENTER);
        RoundedPanel pipeCard = new RoundedPanel(new BorderLayout());
        pipeCard.setBackground(Theme.SURFACE);
        pipeCard.radius(14);
        pipeCard.setBorder(UI.pad(12, 8, 6, 8));
        pipeCard.add(pipeline);
        upper.add(pipeCard, BorderLayout.SOUTH);
        body.add(upper, BorderLayout.NORTH);
        body.add(lower, BorderLayout.CENTER);

        RoundedPanel card = UI.card("Análisis de riesgo", "Resultado del motor RBA para el último intento", body);
        showEmptyFactors("Aún no se ha evaluado ningún intento.");
        return card;
    }

    // =================================================================== acciones

    private void run(String user, String pass, String ip, String device, LocalTime time) {
        userField.setText(user);
        passField.setText(pass);
        ipCombo.setSelectedItem(ip);
        deviceCombo.setSelectedItem(device);
        if (time == null) {
            realTime.setSelected(true);
            timeSpinner.setEnabled(false);
        } else {
            simTime.setSelected(true);
            timeSpinner.setEnabled(true);
            setSpinnerTime(time);
        }
        updateIpInfo();
        doLogin();
    }

    private void impossibleTravel() {
        // Primero un acceso legítimo desde Lima…
        AuthResult first = auth.login("jperez", "Lima2026$".toCharArray(), "179.6.22.140", DeviceCatalog.IPHONE,
                LocalDate.now().atTime(10, 0));
        Toast.show(this, "Paso 1 · acceso desde Lima", "jperez inició sesión desde su iPhone en Lima ("
                + first.status().getLabel().toLowerCase() + "). Ahora se intenta desde Madrid…", Theme.ACCENT, Icons.Type.GLOBE, 4000);
        // …y segundos después desde Madrid
        run("jperez", "Lima2026$", "88.27.14.201", DeviceCatalog.IPHONE, LocalTime.of(10, 1));
    }

    private void doLogin() {
        String user = userField.getText().trim();
        char[] pass = passField.getPassword();
        Object ipObj = ipCombo.getEditor().getItem();
        String ip = ipObj == null ? "" : ipObj.toString().trim();
        Object devObj = deviceCombo.getEditor().getItem();
        String device = devObj == null ? "" : devObj.toString().trim();

        if (user.isEmpty() || pass.length == 0) {
            Toast.show(this, "Faltan datos", "Introduce usuario y contraseña.", Theme.WARNING, Icons.Type.WARNING, 2500);
            return;
        }
        if (!NetworkDirectory.isValidIpv4(ip)) {
            Toast.show(this, "IP no válida", "'" + ip + "' no es una dirección IPv4 válida.", Theme.DANGER, Icons.Type.CROSS, 3000);
            return;
        }
        if (device.isEmpty()) device = DeviceCatalog.WINDOWS_CHROME;
        LocalDateTime sim = simTime.isSelected() ? LocalDate.now().atTime(getSpinnerTime()) : null;

        AuthResult r = auth.login(user, pass, ip, device, sim);
        showResult(r);
        if (r.status() == AuthStatus.MFA_REQUIRED) {
            Toast.show(this, "SMS simulado enviado", "Código para <b>" + r.context().username() + "</b>: <b style='color:#22D3EE'>"
                    + r.challenge().getCode() + "</b>", Theme.CYAN, Icons.Type.PHONE, 6000);
            SwingUtilities.invokeLater(() -> {
                AuthResult fin = MfaDialog.prompt(SwingUtilities.getWindowAncestor(this), auth, r);
                if (fin == null) {
                    statusTitle.setText("Desafío MFA cancelado");
                    statusTitle.setForeground(Theme.TEXT_DIM);
                    statusMsg.setText("El usuario canceló la verificación. No se creó ninguna sesión.");
                    pipeline.setStates(State.OK, riskState(r.assessment()), State.OK, State.WARN, State.FAIL);
                } else {
                    showResult(fin);
                }
            });
        }
    }

    private void clearResult() {
        gauge.reset();
        pipeline.reset();
        statusIcon.setIcon(Icons.of(Icons.Type.SHIELD, 26, Theme.TEXT_MUTED));
        statusTitle.setText("Esperando un intento…");
        statusTitle.setForeground(Theme.TEXT_DIM);
        statusMsg.setText("Completa el formulario o elige un escenario rápido.");
        chips.removeAll();
        sessionLabel.setText(" ");
        factorTotal.setText(" ");
        resultCard.accent(null);
        showEmptyFactors("Aún no se ha evaluado ningún intento.");
        revalidate();
        repaint();
    }

    // =================================================================== resultado

    private void showResult(AuthResult r) {
        RiskAssessment ra = r.assessment();
        Color sc = Theme.statusColor(r.status());
        gauge.setThresholds(sys.getConfig().getMfaThreshold(), sys.getConfig().getBlockThreshold());
        if (ra != null) gauge.setScore(ra.score());

        Icons.Type icon = switch (r.status()) {
            case SUCCESS -> Icons.Type.CHECK;
            case MFA_REQUIRED -> Icons.Type.PHONE;
            case ACCOUNT_LOCKED -> Icons.Type.LOCK;
            case BLOCKED_BY_RISK -> Icons.Type.SHIELD;
            default -> Icons.Type.CROSS;
        };
        statusIcon.setIcon(Icons.of(icon, 26, sc));
        statusTitle.setText(r.status().getLabel());
        statusTitle.setForeground(sc);
        statusMsg.setText(r.message());
        resultCard.accent(sc);

        chips.removeAll();
        if (r.context() != null) {
            var ctx = r.context();
            chips.add(chip(ctx.username(), Theme.ACCENT, Icons.Type.USER));
            chips.add(chip(ctx.ip() + " · " + ctx.location().display(), Theme.CYAN, Icons.Type.GLOBE));
            chips.add(chip(ctx.device(), Theme.PURPLE, Icons.Type.DEVICE));
            chips.add(chip((ctx.simulatedTime() ? "Hora simulada " : "Hora real ")
                    + ctx.attemptTime().toLocalTime().withSecond(0).withNano(0), Theme.TEXT_DIM, Icons.Type.CLOCK));
        }
        if (ra != null) chips.add(chip(ra.decision().getLabel(), Theme.decisionColor(ra.decision()), Icons.Type.SHIELD));

        if (r.session() != null) {
            sessionLabel.setText("Sesión " + r.session().shortToken() + "  ·  expira "
                    + r.session().getExpiresAt().format(HMS) + (r.session().isMfaVerified() ? "  ·  verificada con MFA" : ""));
            sessionLabel.setForeground(Theme.SUCCESS);
        } else {
            sessionLabel.setText(" ");
        }

        // pipeline
        if (ra != null) {
            State risk = riskState(ra);
            State cred, dec, ses;
            switch (r.status()) {
                case SUCCESS -> {
                    cred = State.OK;
                    dec = ra.decision() == Decision.CHALLENGE ? State.WARN : State.OK;
                    ses = State.OK;
                }
                case MFA_REQUIRED -> { cred = State.OK; dec = State.WARN; ses = State.IDLE; }
                case INVALID_CREDENTIALS -> { cred = State.FAIL; dec = State.SKIP; ses = State.SKIP; }
                case ACCOUNT_LOCKED -> { cred = State.FAIL; dec = State.FAIL; ses = State.SKIP; }
                case BLOCKED_BY_RISK -> { cred = State.SKIP; dec = State.FAIL; ses = State.SKIP; }
                default -> { cred = State.OK; dec = State.WARN; ses = State.FAIL; }
            }
            pipeline.setStates(State.OK, risk, cred, dec, ses);
        }

        // factores
        factorList.removeAll();
        if (ra == null || ra.factors().isEmpty()) {
            showEmptyFactors("Ninguna regla detectó anomalías: el contexto coincide con el perfil habitual del usuario.");
        } else {
            for (RiskFactor f : ra.factors()) {
                factorList.add(new FactorRow(f));
                factorList.add(UI.vgap(6));
            }
        }
        if (ra != null) {
            int raw = ra.factors().stream().mapToInt(RiskFactor::points).sum();
            factorTotal.setText("Σ " + raw + " pts → " + ra.score() + "/100" + (raw != ra.score() ? " (acotado)" : ""));
            factorTotal.setForeground(Theme.riskColor(ra.level()));
        }
        factorList.revalidate();
        factorList.repaint();
        chips.revalidate();
        chips.repaint();
        updateIpInfo();
    }

    private static State riskState(RiskAssessment ra) {
        return ra.level() == RiskLevel.LOW ? State.OK : ra.level() == RiskLevel.MEDIUM ? State.WARN : State.FAIL;
    }

    private void showEmptyFactors(String text) {
        factorList.removeAll();
        RoundedPanel empty = new RoundedPanel(new BorderLayout(12, 0));
        empty.setBackground(Theme.alpha(Theme.SUCCESS, 0));
        empty.setBackground(Theme.SURFACE);
        empty.radius(12);
        empty.setBorder(UI.pad(14, 16, 14, 16));
        JLabel ic = new JLabel(Icons.of(Icons.Type.SHIELD, 22, Theme.TEXT_MUTED));
        empty.add(ic, BorderLayout.WEST);
        empty.add(UI.paragraph(text, Theme.TEXT_DIM, 12.5f), BorderLayout.CENTER);
        empty.setAlignmentX(0f);
        empty.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        factorList.add(empty);
        factorList.revalidate();
        factorList.repaint();
    }

    private static Badge chip(String text, Color c, Icons.Type icon) {
        Badge b = new Badge(text, c);
        b.setIcon(Icons.of(icon, 13, Theme.mix(c, Color.WHITE, 0.25)));
        b.setIconTextGap(6);
        b.setFont(Theme.font(11.5f));
        return b;
    }

    private void updateIpInfo() {
        Object o = ipCombo.getEditor().getItem();
        String ip = o == null ? "" : o.toString().trim();
        ipInfoPanel.removeAll();
        if (!NetworkDirectory.isValidIpv4(ip)) {
            ipInfoPanel.add(chip("IPv4 no válida", Theme.DANGER, Icons.Type.WARNING));
        } else {
            IpInfo info = NetworkDirectory.lookup(ip);
            NetworkType t = info.networkType();
            Color tc = t.getBaseRisk() >= 25 ? Theme.DANGER : t.getBaseRisk() >= 15 ? Theme.WARNING
                    : t == NetworkType.UNKNOWN ? Theme.TEXT_DIM : Theme.SUCCESS;
            ipInfoPanel.add(chip(info.location().countryCode() + " · " + info.location().city(), Theme.CYAN, Icons.Type.GLOBE));
            ipInfoPanel.add(chip(t.getLabel(), tc, Icons.Type.SHIELD));
            if (sys.getEngine().isBlacklisted(ip)) ipInfoPanel.add(chip("Lista negra", Theme.CRITICAL, Icons.Type.WARNING));
            BehaviorProfile p = sys.getEngine().getProfile(userField.getText().trim().toLowerCase());
            if (p != null && p.getKnownIps().contains(ip)) ipInfoPanel.add(chip("IP conocida", Theme.SUCCESS, Icons.Type.CHECK));
        }
        ipInfoPanel.revalidate();
        ipInfoPanel.repaint();
    }

    private void setSpinnerTime(LocalTime t) {
        Date d = Date.from(LocalDate.now().atTime(t).atZone(ZoneId.systemDefault()).toInstant());
        timeSpinner.setValue(d);
    }

    private LocalTime getSpinnerTime() {
        Date d = (Date) timeSpinner.getValue();
        return d.toInstant().atZone(ZoneId.systemDefault()).toLocalTime().withSecond(0).withNano(0);
    }

    @Override
    public void refresh() {
        gauge.setThresholds(sys.getConfig().getMfaThreshold(), sys.getConfig().getBlockThreshold());
        updateIpInfo();
    }

    /** Renderizador de IPs con su ubicación. */
    private static class IpRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean sel, boolean focus) {
            JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, sel, focus);
            String ip = String.valueOf(value);
            IpInfo info = NetworkDirectory.lookup(ip);
            l.setText(index == -1 ? ip : "<html><span style='font-family:monospace'><b>" + ip + "</b></span>&nbsp;&nbsp;"
                    + "<span style='color:" + (sel ? "#DDE6FF" : "#9AA8C0") + "'>" + info.location().display()
                    + " · " + info.networkType().getLabel() + "</span></html>");
            l.setBorder(UI.pad(6, 8, 6, 8));
            l.setBackground(sel && index != -1 ? Theme.ACCENT_DARK : Theme.INPUT);
            l.setForeground(Theme.TEXT);
            return l;
        }
    }
}
