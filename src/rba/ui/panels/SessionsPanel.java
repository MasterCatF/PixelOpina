package rba.ui.panels;

import rba.model.Session;
import rba.service.SecuritySystem;
import rba.ui.Theme;
import rba.ui.components.Icons;
import rba.ui.components.ModernButton;
import rba.ui.components.RoundedPanel;
import rba.ui.components.Toast;
import rba.ui.components.UI;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Sesiones activas con cuenta regresiva de expiración y revocación manual. */
public class SessionsPanel extends JPanel implements Refreshable {

    private static final DateTimeFormatter HMS = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final SecuritySystem sys;
    private final SessionModel model = new SessionModel();
    private final JTable table = new JTable(model);
    private final JLabel countLabel = UI.label("0", 30f, true, Theme.TEXT);

    public SessionsPanel(SecuritySystem sys) {
        super(new BorderLayout());
        this.sys = sys;
        setOpaque(false);

        ModernButton renew = new ModernButton("Renovar", Icons.Type.REFRESH, ModernButton.Style.SECONDARY);
        ModernButton revoke = new ModernButton("Revocar", Icons.Type.LOGOUT, ModernButton.Style.WARNING);
        ModernButton revokeAll = new ModernButton("Revocar todas", Icons.Type.TRASH, ModernButton.Style.DANGER);
        renew.addActionListener(e -> {
            Session s = selected();
            if (s != null && sys.getSessions().touch(s.getToken())) {
                Toast.show(this, "Sesión renovada", "Expiración deslizante: +" + sys.getConfig().getSessionMinutes()
                        + " min para " + s.getUsername(), Theme.ACCENT, Icons.Type.REFRESH, 2500);
                refresh();
            }
        });
        revoke.addActionListener(e -> {
            Session s = selected();
            if (s != null && sys.getSessions().revoke(s.getToken(), "revocada por administrador")) refresh();
        });
        revokeAll.addActionListener(e -> {
            int n = sys.getSessions().revokeAll("cierre global por administrador");
            Toast.show(this, "Sesiones revocadas", n + " sesión(es) cerradas.", Theme.WARNING, Icons.Type.LOGOUT, 2500);
            refresh();
        });

        JPanel content = UI.transparent(new BorderLayout(0, 16));
        content.setBorder(UI.pad(20, 26, 20, 26));
        content.add(UI.pageHeader("Sesiones activas", "HashMap<token, Session> con expiración deslizante y revocación",
                renew, revoke, revokeAll), BorderLayout.NORTH);

        UI.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setCellRenderer(new UI.CellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, s, f, r, c);
                setFont(Theme.mono(12f));
                if (!s) setForeground(Theme.CYAN);
                return this;
            }
        });
        table.getColumnModel().getColumn(6).setCellRenderer(new UI.PillRenderer(v -> Theme.scoreColor((Integer) v)));
        table.getColumnModel().getColumn(7).setCellRenderer(new UI.PillRenderer(v -> "Sí".equals(v) ? Theme.SUCCESS : Theme.TEXT_MUTED));
        table.getColumnModel().getColumn(9).setCellRenderer(new UI.PillRenderer(v -> {
            String s = String.valueOf(v);
            return s.startsWith("00:") || s.startsWith("01:") ? Theme.DANGER : s.startsWith("0") ? Theme.WARNING : Theme.SUCCESS;
        }));
        int[] w = {170, 90, 130, 120, 140, 190, 70, 60, 80, 90};
        for (int i = 0; i < w.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(w[i]);

        JComponent tableCard = UI.tableCard(table);
        RoundedPanel list = UI.card("Sesiones", "Se purgan automáticamente al expirar (cada segundo)", tableCard);

        // tarjetas informativas
        JPanel info = UI.transparent(new GridLayout(1, 3, 14, 0));
        RoundedPanel count = new RoundedPanel(new BorderLayout(0, 4));
        count.accent(Theme.CYAN);
        count.setBorder(UI.pad(16, 18, 16, 18));
        count.add(UI.label("SESIONES ACTIVAS", 10.5f, true, Theme.TEXT_DIM), BorderLayout.NORTH);
        count.add(countLabel, BorderLayout.CENTER);
        info.add(count);
        info.add(infoCard("Token de sesión", "256 bits de SecureRandom en hexadecimal. Imposible de adivinar por fuerza bruta.",
                Icons.Type.KEY, Theme.ACCENT));
        info.add(infoCard("Ciclo de vida", "Se crea tras un acceso aprobado (con o sin MFA), se renueva con actividad y "
                + "se revoca al cambiar la contraseña o bloquear la cuenta.", Icons.Type.CLOCK, Theme.PURPLE));
        info.setPreferredSize(new Dimension(800, 120));

        JPanel center = UI.transparent(new BorderLayout(0, 16));
        center.add(info, BorderLayout.NORTH);
        center.add(list, BorderLayout.CENTER);
        content.add(center, BorderLayout.CENTER);
        add(UI.page(content), BorderLayout.CENTER);
        refresh();
    }

    private JComponent infoCard(String title, String text, Icons.Type icon, java.awt.Color c) {
        RoundedPanel p = new RoundedPanel(new BorderLayout(0, 6));
        p.accent(c);
        p.setBorder(UI.pad(16, 18, 14, 18));
        JLabel t = UI.label(title, 13.5f, true, Theme.TEXT);
        t.setIcon(Icons.of(icon, 16, c));
        t.setIconTextGap(8);
        p.add(t, BorderLayout.NORTH);
        p.add(UI.paragraph(text, Theme.TEXT_DIM, 12f), BorderLayout.CENTER);
        return p;
    }

    private Session selected() {
        int r = table.getSelectedRow();
        if (r < 0) {
            Toast.show(this, "Selecciona una sesión", "Elige una fila de la tabla primero.", Theme.WARNING, Icons.Type.WARNING, 2000);
            return null;
        }
        return model.sessions.get(r);
    }

    @Override
    public void refresh() {
        int sel = table.getSelectedRow();
        String token = sel >= 0 && sel < model.sessions.size() ? model.sessions.get(sel).getToken() : null;
        model.reload();
        countLabel.setText(String.valueOf(model.sessions.size()));
        if (token != null) {
            for (int i = 0; i < model.sessions.size(); i++) {
                if (model.sessions.get(i).getToken().equals(token)) table.setRowSelectionInterval(i, i);
            }
        }
    }

    @Override
    public void tick() {
        if (isShowing()) refresh();
    }

    private class SessionModel extends AbstractTableModel {
        private final String[] cols = {"Token", "Usuario", "Rol", "IP", "Ubicación", "Dispositivo", "Riesgo", "MFA", "Inicio", "Expira en"};
        private List<Session> sessions = new ArrayList<>();

        void reload() {
            sessions = sys.getSessions().getActiveSessions();
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return sessions.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }

        @Override
        public Object getValueAt(int r, int c) {
            Session s = sessions.get(r);
            return switch (c) {
                case 0 -> s.shortToken();
                case 1 -> s.getUsername();
                case 2 -> s.getRole().getDisplayName();
                case 3 -> s.getIpInfo().ip();
                case 4 -> s.getIpInfo().location().display();
                case 5 -> s.getDevice();
                case 6 -> s.getRiskScore();
                case 7 -> s.isMfaVerified() ? "Sí" : "No";
                case 8 -> s.getCreatedAt().format(HMS);
                default -> {
                    long left = s.secondsLeft(LocalDateTime.now());
                    yield String.format("%02d:%02d", left / 60, left % 60);
                }
            };
        }
    }
}
