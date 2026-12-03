package rba.ui.panels;

import rba.audit.AuditLogger;
import rba.model.AuditEvent;
import rba.model.IpInfo;
import rba.model.LogLevel;
import rba.model.RiskLevel;
import rba.risk.NetworkDirectory;
import rba.risk.RiskEngine;
import rba.service.AuthStats;
import rba.service.SecuritySystem;
import rba.ui.Theme;
import rba.ui.components.Charts;
import rba.ui.components.ColumnsLayout;
import rba.ui.components.Icons;
import rba.ui.components.ModernButton;
import rba.ui.components.RoundedPanel;
import rba.ui.components.StatCard;
import rba.ui.components.UI;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.geom.Ellipse2D;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Panel de control con métricas en vivo del motor RBA. */
public class DashboardPanel extends JPanel implements Refreshable {

    private static final DateTimeFormatter HMS = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final SecuritySystem sys;
    private final StatCard total = new StatCard("Intentos evaluados", Icons.Type.KEY, Theme.ACCENT);
    private final StatCard success = new StatCard("Accesos concedidos", Icons.Type.CHECK, Theme.SUCCESS);
    private final StatCard mfa = new StatCard("Desafíos MFA", Icons.Type.PHONE, Theme.WARNING);
    private final StatCard blocked = new StatCard("Bloqueos RBA", Icons.Type.SHIELD, Theme.DANGER);
    private final StatCard locked = new StatCard("Cuentas bloqueadas", Icons.Type.LOCK, Theme.CRITICAL);
    private final StatCard sessions = new StatCard("Sesiones activas", Icons.Type.CLOCK, Theme.CYAN);
    private final Charts.ScoreLineChart line = new Charts.ScoreLineChart();
    private final Charts.BarChart bars = new Charts.BarChart();
    private final IpTableModel ipModel = new IpTableModel();
    private final JPanel alerts = UI.vbox();
    private final JLabel updated = UI.muted("");

    public DashboardPanel(SecuritySystem sys) {
        super(new BorderLayout());
        this.sys = sys;
        setOpaque(false);

        ModernButton refresh = new ModernButton("Actualizar", Icons.Type.REFRESH, ModernButton.Style.SECONDARY);
        refresh.addActionListener(e -> refresh());

        JPanel content = UI.transparent(new BorderLayout(0, 16));
        content.setBorder(UI.pad(20, 26, 20, 26));
        content.add(UI.pageHeader("Panel de control", "Métricas en tiempo real del motor de autenticación basada en riesgo",
                updated, refresh), BorderLayout.NORTH);

        JPanel stats = UI.transparent(new GridLayout(1, 6, 14, 0));
        stats.add(total);
        stats.add(success);
        stats.add(mfa);
        stats.add(blocked);
        stats.add(locked);
        stats.add(sessions);

        JPanel charts = UI.transparent(new ColumnsLayout(14, 0.62, 0.38));
        line.setPreferredSize(new Dimension(500, 175));
        charts.add(UI.card("Puntaje de riesgo por intento", "Últimos 40 intentos con los umbrales de decisión", line));
        bars.setPreferredSize(new Dimension(300, 175));
        charts.add(UI.card("Distribución por nivel", "Clasificación de los intentos evaluados", bars));

        JTable ipTable = new JTable(ipModel);
        UI.styleTable(ipTable);
        ipTable.getColumnModel().getColumn(5).setCellRenderer(new UI.PillRenderer(v -> v == null ? null : Theme.scoreColor((Integer) v)));
        ipTable.getColumnModel().getColumn(6).setCellRenderer(new UI.PillRenderer(v -> switch (String.valueOf(v)) {
            case "Lista negra" -> Theme.CRITICAL;
            case "Sospechosa" -> Theme.DANGER;
            case "Vigilada" -> Theme.WARNING;
            case "Confianza" -> Theme.CYAN;
            default -> Theme.SUCCESS;
        }));
        int[] widths = {125, 160, 65, 55, 65, 70, 105};
        for (int i = 0; i < widths.length; i++) ipTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        JComponent tableCard = UI.tableCard(ipTable);
        tableCard.setPreferredSize(new Dimension(600, 175));
        RoundedPanel ipCard = UI.card("Inteligencia de amenazas por IP", "Construida con HashMap<IP, estadísticas>", tableCard);

        alerts.setBorder(UI.pad(0, 0, 0, 4));
        JComponent alertScroll = UI.vscroll(alerts);
        alertScroll.setPreferredSize(new Dimension(360, 175));
        RoundedPanel alertCard = UI.card("Alertas recientes", "Eventos WARN / ALERT / CRITICAL", alertScroll);

        JPanel bottom = UI.transparent(new ColumnsLayout(14, 0.62, 0.38));
        bottom.add(ipCard);
        bottom.add(alertCard);

        JPanel rows = UI.transparent(new BorderLayout(0, 14));
        rows.add(stats, BorderLayout.NORTH);
        JPanel lower = UI.transparent(new GridLayout(2, 1, 0, 14));
        lower.add(charts);
        lower.add(bottom);
        rows.add(lower, BorderLayout.CENTER);
        content.add(rows, BorderLayout.CENTER);

        add(UI.page(content), BorderLayout.CENTER);
        refresh();
    }

    @Override
    public void refresh() {
        AuthStats.Snapshot s = sys.getAuth().getStats();
        total.setValue(String.valueOf(s.total()));
        total.setFooter(s.total() == 0 ? "sin actividad" : "evaluados por " + sys.getEngine().getRules().size() + " reglas");
        success.setValue(String.valueOf(s.success()));
        success.setFooter(s.successRate() + "% de los intentos");
        mfa.setValue(String.valueOf(s.mfaIssued()));
        mfa.setFooter(s.mfaPassed() + " verificados correctamente");
        blocked.setValue(String.valueOf(s.blocked()));
        blocked.setFooter(s.failed() + " fallos de credenciales");

        long lockedNow = sys.getUsers().findAll().stream().filter(u -> u.isLocked(java.time.LocalDateTime.now())).count();
        locked.setValue(String.valueOf(lockedNow));
        locked.setFooter(s.locked() + " intentos rechazados");
        sessions.setValue(String.valueOf(sys.getSessions().count()));
        sessions.setFooter("expiran a los " + sys.getConfig().getSessionMinutes() + " min");

        line.setData(s.recentScores(), sys.getConfig().getMfaThreshold(), sys.getConfig().getBlockThreshold());
        List<Charts.BarChart.Bar> list = new ArrayList<>();
        for (RiskLevel l : RiskLevel.values()) list.add(new Charts.BarChart.Bar(l.getLabel(), s.byLevel().get(l), Theme.riskColor(l)));
        bars.setBars(list);

        ipModel.reload();
        rebuildAlerts();
        updated.setText("Actualizado " + LocalTime.now().format(HMS) + "   ");
    }

    @Override
    public void tick() {
        sessions.setValue(String.valueOf(sys.getSessions().count()));
    }

    private void rebuildAlerts() {
        alerts.removeAll();
        List<AuditEvent> evs = AuditLogger.getInstance().getEvents();
        int shown = 0;
        for (int i = evs.size() - 1; i >= 0 && shown < 12; i--) {
            AuditEvent e = evs.get(i);
            if (e.level() == LogLevel.INFO) continue;
            alerts.add(new AlertRow(e));
            alerts.add(UI.vgap(6));
            shown++;
        }
        if (shown == 0) {
            JLabel none = UI.dim("Sin alertas. Prueba un escenario sospechoso en el simulador.");
            none.setIcon(Icons.of(Icons.Type.CHECK, 16, Theme.SUCCESS));
            none.setIconTextGap(8);
            alerts.add(none);
        }
        alerts.revalidate();
        alerts.repaint();
    }

    /** Fila de alerta compacta. */
    private static class AlertRow extends RoundedPanel {
        AlertRow(AuditEvent e) {
            super(new BorderLayout(10, 0));
            Color c = Theme.logColor(e.level());
            setBackground(Theme.SURFACE);
            radius(12).border(Theme.alpha(c, 70));
            setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 12));
            JComponent dot = new JComponent() {
                @Override protected void paintComponent(Graphics g0) {
                    Graphics2D g = (Graphics2D) g0.create();
                    Theme.hints(g);
                    g.setColor(Theme.alpha(c, 60));
                    g.fill(new Ellipse2D.Double(0, 4, 14, 14));
                    g.setColor(c);
                    g.fill(new Ellipse2D.Double(3.5, 7.5, 7, 7));
                    g.dispose();
                }
            };
            dot.setPreferredSize(new Dimension(14, 20));
            JPanel west = UI.transparent(new BorderLayout());
            west.add(dot, BorderLayout.NORTH);
            add(west, BorderLayout.WEST);
            JPanel txt = UI.vbox();
            JPanel top = UI.transparent(new BorderLayout());
            top.add(UI.label(e.type().getLabel(), 12.5f, true, Theme.TEXT), BorderLayout.WEST);
            top.add(UI.label(e.timestamp().toLocalTime().format(HMS), 11f, false, Theme.TEXT_MUTED), BorderLayout.EAST);
            top.setAlignmentX(0f);
            txt.add(top);
            String det = e.details().length() > 70 ? e.details().substring(0, 70) + "…" : e.details();
            JLabel d = UI.label(e.username() + " @ " + e.ip() + " · " + det, 11.5f, false, Theme.TEXT_DIM);
            d.setToolTipText(e.details());
            d.setAlignmentX(0f);
            txt.add(d);
            add(txt, BorderLayout.CENTER);
            setAlignmentX(0f);
        }

        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
    }

    /** Modelo de la tabla de IPs. */
    private class IpTableModel extends AbstractTableModel {
        private final String[] cols = {"IP", "Ubicación", "Intentos", "Fallos", "Cuentas", "Riesgo", "Estado"};
        private final List<Object[]> rows = new ArrayList<>();

        void reload() {
            rows.clear();
            RiskEngine eng = sys.getEngine();
            List<Map.Entry<String, RiskEngine.IpStats>> entries = new ArrayList<>(eng.getIpStats().entrySet());
            entries.sort(Comparator.comparingInt((Map.Entry<String, RiskEngine.IpStats> en) -> en.getValue().getMaxScore())
                    .thenComparingInt(en -> en.getValue().getAttempts()).reversed());
            for (Map.Entry<String, RiskEngine.IpStats> en : entries) {
                String ip = en.getKey();
                RiskEngine.IpStats st = en.getValue();
                IpInfo info = NetworkDirectory.lookup(ip);
                String state;
                if (eng.isBlacklisted(ip)) state = "Lista negra";
                else if (st.getMaxScore() >= sys.getConfig().getBlockThreshold()) state = "Sospechosa";
                else if (st.getMaxScore() >= sys.getConfig().getMfaThreshold() || st.getFailures() >= 3) state = "Vigilada";
                else if (eng.isTrusted(ip)) state = "Confianza";
                else state = "Normal";
                rows.add(new Object[]{ip, info.location().city() + " · " + info.networkType().getLabel(), st.getAttempts(),
                        st.getFailures(), st.getDistinctUsers(), st.getMaxScore(), state});
            }
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }
        @Override public Object getValueAt(int r, int c) { return rows.get(r)[c]; }
        @Override public Class<?> getColumnClass(int c) { return c >= 2 && c <= 5 ? Integer.class : String.class; }
    }
}
