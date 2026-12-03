package rba.ui.panels;

import rba.audit.AuditLogger;
import rba.model.EventType;
import rba.risk.NetworkDirectory;
import rba.risk.RiskConfig;
import rba.risk.RiskEngine;
import rba.risk.RiskRule;
import rba.service.SecuritySystem;
import rba.ui.Theme;
import rba.ui.components.Badge;
import rba.ui.components.Charts;
import rba.ui.components.Icons;
import rba.ui.components.ModernButton;
import rba.ui.components.RoundedPanel;
import rba.ui.components.Toast;
import rba.ui.components.UI;

import javax.swing.DefaultListModel;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

/** Ajustes del motor: umbrales, políticas, reglas activas y listas de IPs. */
public class SettingsPanel extends JPanel implements Refreshable {

    private final SecuritySystem sys;
    private final RiskConfig cfg;
    private final JSlider mfaSlider = new JSlider(5, 95);
    private final JSlider blockSlider = new JSlider(10, 100);
    private final JLabel mfaValue = UI.label("", 18f, true, Theme.WARNING);
    private final JLabel blockValue = UI.label("", 18f, true, Theme.DANGER);
    private final Charts.ThresholdBar thresholdBar = new Charts.ThresholdBar();
    private final JSpinner maxFailures = spinner(1, 20, 1);
    private final JSpinner lockMinutes = spinner(1, 1440, 1);
    private final JSpinner window = spinner(1, 240, 1);
    private final JSpinner sessionMin = spinner(1, 600, 1);
    private final JSpinner otpSec = spinner(15, 900, 15);
    private final JSpinner travel = spinner(100, 5000, 50);
    private final DefaultListModel<String> blackModel = new DefaultListModel<>();
    private final DefaultListModel<String> trustModel = new DefaultListModel<>();

    public SettingsPanel(SecuritySystem sys) {
        super(new BorderLayout());
        this.sys = sys;
        this.cfg = sys.getConfig();
        setOpaque(false);

        ModernButton apply = new ModernButton("Aplicar cambios", Icons.Type.CHECK, ModernButton.Style.PRIMARY);
        ModernButton reset = new ModernButton("Valores por defecto", Icons.Type.REFRESH, ModernButton.Style.SECONDARY);
        apply.addActionListener(e -> apply());
        reset.addActionListener(e -> {
            RiskConfig def = new RiskConfig();
            mfaSlider.setValue(def.getMfaThreshold());
            blockSlider.setValue(def.getBlockThreshold());
            maxFailures.setValue(def.getMaxFailures());
            lockMinutes.setValue(def.getLockMinutes());
            window.setValue(def.getFailureWindowMinutes());
            sessionMin.setValue(def.getSessionMinutes());
            otpSec.setValue(def.getOtpSeconds());
            travel.setValue(def.getTravelSpeedKmh());
            apply();
        });

        JPanel content = UI.transparent(new BorderLayout(0, 16));
        content.setBorder(UI.pad(20, 26, 20, 26));
        content.add(UI.pageHeader("Configuración del motor RBA", "Ajusta la sensibilidad, las políticas y las reglas activas",
                reset, apply), BorderLayout.NORTH);

        JPanel left = UI.transparent(new BorderLayout(0, 16));
        JPanel leftTop = UI.transparent(new BorderLayout(0, 16));
        leftTop.add(buildThresholds(), BorderLayout.NORTH);
        leftTop.add(buildPolicies(), BorderLayout.CENTER);
        left.add(leftTop, BorderLayout.NORTH);
        left.add(buildIpLists(), BorderLayout.CENTER);
        JComponent rules = buildRules();
        rules.setPreferredSize(new Dimension(400, 300));
        JPanel grid = UI.transparent(new rba.ui.components.ColumnsLayout(16, 0.5, 0.5));
        grid.add(left);
        grid.add(rules);
        content.add(grid, BorderLayout.CENTER);
        add(UI.page(content), BorderLayout.CENTER);

        load();
    }

    private static JSpinner spinner(int min, int max, int step) {
        JSpinner s = new JSpinner(new SpinnerNumberModel(min, min, max, step));
        UI.styleSpinner(s);
        s.setPreferredSize(new Dimension(110, 36));
        return s;
    }

    // =================================================================== tarjetas

    private JComponent buildThresholds() {
        UI.styleSlider(mfaSlider, Theme.WARNING);
        UI.styleSlider(blockSlider, Theme.DANGER);
        mfaSlider.addChangeListener(e -> syncSliders(true));
        blockSlider.addChangeListener(e -> syncSliders(false));

        JPanel body = UI.vbox();
        body.add(sliderRow("Umbral para exigir MFA", mfaSlider, mfaValue));
        body.add(UI.vgap(8));
        body.add(sliderRow("Umbral para bloquear el acceso", blockSlider, blockValue));
        body.add(UI.vgap(14));
        thresholdBar.setAlignmentX(0f);
        thresholdBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        body.add(thresholdBar);
        RoundedPanel card = UI.card("Umbrales de decisión", "Puntaje 0–100 → permitir, pedir MFA o bloquear", body);
        card.accent(Theme.WARNING);
        return card;
    }

    private JComponent sliderRow(String label, JSlider s, JLabel value) {
        JPanel p = UI.transparent(new BorderLayout(12, 0));
        JPanel left = UI.transparent(new BorderLayout(0, 4));
        left.add(UI.fieldLabel(label), BorderLayout.NORTH);
        left.add(s, BorderLayout.CENTER);
        p.add(left, BorderLayout.CENTER);
        value.setPreferredSize(new Dimension(44, 30));
        value.setHorizontalAlignment(JLabel.RIGHT);
        p.add(value, BorderLayout.EAST);
        p.setAlignmentX(0f);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        return p;
    }

    private void syncSliders(boolean mfaChanged) {
        if (mfaChanged && mfaSlider.getValue() >= blockSlider.getValue()) blockSlider.setValue(mfaSlider.getValue() + 5);
        if (!mfaChanged && blockSlider.getValue() <= mfaSlider.getValue()) mfaSlider.setValue(blockSlider.getValue() - 5);
        mfaValue.setText(String.valueOf(mfaSlider.getValue()));
        blockValue.setText(String.valueOf(blockSlider.getValue()));
        thresholdBar.setThresholds(mfaSlider.getValue(), blockSlider.getValue());
    }

    private JComponent buildPolicies() {
        JPanel g = UI.transparent(new GridLayout(3, 2, 14, 12));
        g.add(UI.field("Fallos antes del bloqueo", maxFailures));
        g.add(UI.field("Duración del bloqueo (min)", lockMinutes));
        g.add(UI.field("Ventana de fallos (min)", window));
        g.add(UI.field("Duración de sesión (min)", sessionMin));
        g.add(UI.field("Validez del código OTP (s)", otpSec));
        g.add(UI.field("Velocidad de viaje máx. (km/h)", travel));
        RoundedPanel card = UI.card("Políticas de cuenta y sesión", "Se aplican al pulsar «Aplicar cambios»", g);
        card.accent(Theme.ACCENT);
        return card;
    }

    private JComponent buildRules() {
        JPanel list = UI.vbox();
        RiskEngine eng = sys.getEngine();
        for (RiskRule r : eng.getRules()) {
            list.add(ruleRow(r, eng));
            list.add(UI.vgap(8));
        }
        RoundedPanel card = UI.card("Reglas del motor (patrón Strategy)",
                eng.getRules().size() + " reglas evaluadas en orden · desactiva una para ver su efecto", UI.vscroll(list));
        list.setBorder(UI.pad(0, 0, 0, 8));
        card.accent(Theme.PURPLE);
        return card;
    }

    private JComponent ruleRow(RiskRule r, RiskEngine eng) {
        RoundedPanel p = new RoundedPanel(new BorderLayout(12, 0));
        p.setBackground(Theme.SURFACE);
        p.radius(12);
        p.setBorder(UI.pad(10, 12, 10, 12));
        JCheckBox cb = new JCheckBox();
        cb.setOpaque(false);
        cb.setSelected(eng.isRuleEnabled(r.id()));
        cb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        cb.addActionListener(e -> {
            eng.setRuleEnabled(r.id(), cb.isSelected());
            p.border(cb.isSelected() ? Theme.BORDER : Theme.alpha(Theme.DANGER, 90));
            AuditLogger.getInstance().warn(EventType.CONFIG_CHANGED, "admin", "-",
                    "Regla " + r.id() + (cb.isSelected() ? " activada" : " DESACTIVADA"));
        });
        p.add(cb, BorderLayout.WEST);
        JPanel t = UI.vbox();
        JPanel head = UI.transparent(new BorderLayout(8, 0));
        head.add(UI.label(r.name(), 13f, true, Theme.TEXT), BorderLayout.WEST);
        Badge id = new Badge(r.id(), r.id().equals("TRUSTED_NETWORK") ? Theme.SUCCESS : Theme.PURPLE);
        id.setFont(Theme.mono(10f));
        JPanel idWrap = UI.transparent(new BorderLayout());
        idWrap.add(id, BorderLayout.EAST);
        head.add(idWrap, BorderLayout.EAST);
        head.setAlignmentX(0f);
        head.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        t.add(head);
        t.add(UI.vgap(3));
        t.add(UI.paragraph(r.description(), Theme.TEXT_DIM, 11.5f));
        p.add(t, BorderLayout.CENTER);
        p.setAlignmentX(0f);
        return p;
    }

    private JComponent buildIpLists() {
        RiskEngine eng = sys.getEngine();
        JPanel g = UI.transparent(new GridLayout(1, 2, 14, 0));
        g.add(ipList("Lista negra", Theme.CRITICAL, blackModel, eng::addToBlacklist, eng::removeFromBlacklist,
                EventType.IP_BLACKLISTED, EventType.IP_UNBLACKLISTED));
        g.add(ipList("IPs de confianza", Theme.SUCCESS, trustModel, eng::addTrusted, eng::removeTrusted,
                EventType.CONFIG_CHANGED, EventType.CONFIG_CHANGED));
        RoundedPanel card = UI.card("Listas de IPs (HashSet)", "Búsqueda O(1) en cada intento", g);
        card.accent(Theme.CRITICAL);
        return card;
    }

    private JComponent ipList(String title, Color color, DefaultListModel<String> model,
                              java.util.function.Predicate<String> add, java.util.function.Predicate<String> remove,
                              EventType addEvent, EventType removeEvent) {
        JPanel p = UI.transparent(new BorderLayout(0, 8));
        JLabel t = UI.label(title, 13f, true, color);
        t.setIcon(Icons.of(Icons.Type.SHIELD, 15, color));
        t.setIconTextGap(6);
        p.add(t, BorderLayout.NORTH);
        JList<String> list = new JList<>(model);
        list.setFont(Theme.mono(12.5f));
        list.setFixedCellHeight(28);
        list.setBackground(Theme.INPUT);
        list.setCellRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                JLabel lb = (JLabel) super.getListCellRendererComponent(l, v, i, s, f);
                lb.setText(v + "   " + NetworkDirectory.lookup(String.valueOf(v)).location().city());
                lb.setBorder(UI.pad(0, 10, 0, 6));
                lb.setBackground(s ? Theme.alpha(color, 90) : Theme.INPUT);
                lb.setForeground(Theme.TEXT);
                return lb;
            }
        });
        JComponent ls = UI.framed(UI.scroll(list));
        ls.setPreferredSize(new Dimension(200, 130));
        p.add(ls, BorderLayout.CENTER);

        JTextField f = UI.textField(10);
        f.setToolTipText("IPv4, p. ej. 45.155.205.233");
        ModernButton addB = new ModernButton("", Icons.Type.PLUS, ModernButton.Style.SECONDARY);
        addB.setPreferredSize(new Dimension(42, 38));
        addB.setToolTipText("Añadir");
        ModernButton delB = new ModernButton("", Icons.Type.TRASH, ModernButton.Style.SECONDARY);
        delB.setPreferredSize(new Dimension(42, 38));
        delB.setToolTipText("Quitar seleccionada");
        Runnable doAdd = () -> {
            String ip = f.getText().trim();
            if (!NetworkDirectory.isValidIpv4(ip)) {
                Toast.show(this, "IP no válida", "Introduce una IPv4 válida.", Theme.DANGER, Icons.Type.CROSS, 2500);
                return;
            }
            if (add.test(ip)) {
                AuditLogger.getInstance().warn(addEvent, "admin", ip, "Añadida a " + title.toLowerCase());
                f.setText("");
                load();
            }
        };
        addB.addActionListener(e -> doAdd.run());
        f.addActionListener(e -> doAdd.run());
        delB.addActionListener(e -> {
            String ip = list.getSelectedValue();
            if (ip != null && remove.test(ip)) {
                AuditLogger.getInstance().info(removeEvent, "admin", ip, "Retirada de " + title.toLowerCase());
                load();
            }
        });
        JPanel row = UI.transparent(new BorderLayout(6, 0));
        row.add(f, BorderLayout.CENTER);
        JPanel bs = UI.transparent(new GridLayout(1, 2, 6, 0));
        bs.add(addB);
        bs.add(delB);
        row.add(bs, BorderLayout.EAST);
        p.add(row, BorderLayout.SOUTH);
        return p;
    }

    // =================================================================== datos

    private void load() {
        mfaSlider.setValue(cfg.getMfaThreshold());
        blockSlider.setValue(cfg.getBlockThreshold());
        syncSliders(true);
        maxFailures.setValue(cfg.getMaxFailures());
        lockMinutes.setValue(cfg.getLockMinutes());
        window.setValue(cfg.getFailureWindowMinutes());
        sessionMin.setValue(cfg.getSessionMinutes());
        otpSec.setValue(cfg.getOtpSeconds());
        travel.setValue(cfg.getTravelSpeedKmh());
        blackModel.clear();
        sys.getEngine().getBlacklist().forEach(blackModel::addElement);
        trustModel.clear();
        sys.getEngine().getTrusted().forEach(trustModel::addElement);
    }

    private void apply() {
        cfg.setMfaThreshold(mfaSlider.getValue());
        cfg.setBlockThreshold(blockSlider.getValue());
        cfg.setMaxFailures((Integer) maxFailures.getValue());
        cfg.setLockMinutes((Integer) lockMinutes.getValue());
        cfg.setFailureWindowMinutes((Integer) window.getValue());
        cfg.setSessionMinutes((Integer) sessionMin.getValue());
        cfg.setOtpSeconds((Integer) otpSec.getValue());
        cfg.setTravelSpeedKmh((Integer) travel.getValue());
        AuditLogger.getInstance().warn(EventType.CONFIG_CHANGED, "admin", "-", cfg.toString());
        Toast.show(this, "Configuración aplicada", cfg.toString(), Theme.SUCCESS, Icons.Type.CHECK, 3500);
    }

    @Override
    public void refresh() { }
}
