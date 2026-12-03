package rba.ui.panels;

import rba.model.Role;
import rba.model.User;
import rba.risk.BehaviorProfile;
import rba.risk.NetworkDirectory;
import rba.security.PasswordHasher;
import rba.service.SecuritySystem;
import rba.ui.Theme;
import rba.ui.components.Badge;
import rba.ui.components.Charts;
import rba.ui.components.Icons;
import rba.ui.components.ModernButton;
import rba.ui.components.RoundedPanel;
import rba.ui.components.Toast;
import rba.ui.components.UI;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.geom.Ellipse2D;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Gestión de usuarios: credenciales hasheadas, estado de bloqueo y perfil de comportamiento. */
public class UsersPanel extends JPanel implements Refreshable {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd/MM HH:mm:ss");

    private final SecuritySystem sys;
    private final UserModel model = new UserModel();
    private final JTable table = new JTable(model);
    private final JPanel detail = UI.vbox();
    private String selectedUser;

    public UsersPanel(SecuritySystem sys) {
        super(new BorderLayout());
        this.sys = sys;
        setOpaque(false);

        ModernButton add = new ModernButton("Nuevo usuario", Icons.Type.PLUS, ModernButton.Style.PRIMARY);
        add.addActionListener(e -> {
            if (UserFormDialog.showNewUser(SwingUtilities.getWindowAncestor(this), sys.getAuth())) {
                refresh();
                Toast.show(this, "Usuario creado", "Credencial almacenada con salt único y SHA-256 iterado.",
                        Theme.SUCCESS, Icons.Type.CHECK, 3000);
            }
        });

        JPanel content = UI.transparent(new BorderLayout(0, 16));
        content.setBorder(UI.pad(20, 26, 20, 26));
        content.add(UI.pageHeader("Usuarios y credenciales",
                "Almacén en " + sys.getUsers().getFile().getFileName() + " · solo se guarda salt + hash, nunca la contraseña", add),
                BorderLayout.NORTH);

        UI.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(2).setCellRenderer(new UI.PillRenderer(v -> roleColor(String.valueOf(v))));
        table.getColumnModel().getColumn(3).setCellRenderer(new UI.PillRenderer(v -> {
            String s = String.valueOf(v);
            return s.startsWith("Bloq") ? Theme.CRITICAL : s.startsWith("Fallos") ? Theme.WARNING : Theme.SUCCESS;
        }));
        UI.CellRenderer mono = new UI.CellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, s, f, r, c);
                setFont(Theme.mono(12f));
                if (!s) setForeground(Theme.CYAN);
                return this;
            }
        };
        table.getColumnModel().getColumn(5).setCellRenderer(mono);
        int[] w = {80, 140, 150, 100, 110, 150};
        for (int i = 0; i < w.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int r = table.getSelectedRow();
            if (r >= 0) {
                selectedUser = model.users.get(table.convertRowIndexToModel(r)).getUsername();
                showDetail();
            }
        });

        RoundedPanel tableCard = UI.card("Cuentas registradas", "Selecciona una fila para ver su credencial y perfil",
                UI.tableCard(table));

        JComponent detailScroll = UI.vscroll(detail);
        detail.setBorder(UI.pad(0, 0, 0, 8));
        RoundedPanel detailCard = UI.card(null, null, detailScroll);
        detailCard.setPreferredSize(new Dimension(430, 600));

        JPanel main = UI.transparent(new rba.ui.components.ColumnsLayout(16, 1.0, 430));
        main.add(tableCard);
        main.add(detailCard);
        content.add(main, BorderLayout.CENTER);
        add(UI.page(content), BorderLayout.CENTER);

        refresh();
        if (model.getRowCount() > 0) table.setRowSelectionInterval(0, 0);
    }

    private static Color roleColor(String role) {
        if (role.equals(Role.ADMIN.getDisplayName())) return Theme.DANGER;
        if (role.equals(Role.ANALYST.getDisplayName())) return Theme.PURPLE;
        return Theme.ACCENT;
    }

    @Override
    public void refresh() {
        String keep = selectedUser;
        model.reload();
        if (keep != null) {
            for (int i = 0; i < model.users.size(); i++) {
                if (model.users.get(i).getUsername().equals(keep)) {
                    table.setRowSelectionInterval(i, i);
                    break;
                }
            }
        }
        showDetail();
    }

    // =================================================================== detalle

    private void showDetail() {
        detail.removeAll();
        User u = selectedUser == null ? null : sys.getUsers().find(selectedUser).orElse(null);
        if (u == null) {
            detail.add(UI.dim("Selecciona un usuario."));
            detail.revalidate();
            detail.repaint();
            return;
        }
        Color rc = roleColor(u.getRole().getDisplayName());

        // cabecera con avatar
        JPanel head = UI.transparent(new BorderLayout(14, 0));
        String initials = initials(u.getFullName());
        JComponent avatar = new JComponent() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.hints(g);
                g.setColor(Theme.alpha(rc, 60));
                g.fill(new Ellipse2D.Double(0, 0, 56, 56));
                g.setColor(rc);
                g.draw(new Ellipse2D.Double(0.5, 0.5, 55, 55));
                g.setFont(Theme.bold(20f));
                int w = g.getFontMetrics().stringWidth(initials);
                g.setColor(Theme.TEXT);
                g.drawString(initials, 28 - w / 2, 35);
                g.dispose();
            }
        };
        avatar.setPreferredSize(new Dimension(56, 56));
        head.add(avatar, BorderLayout.WEST);
        JPanel names = UI.vbox();
        names.add(UI.label(u.getFullName(), 17f, true, Theme.TEXT));
        names.add(UI.label("@" + u.getUsername() + " · creado " + u.getCreatedAt().toLocalDate(), 12f, false, Theme.TEXT_DIM));
        JPanel badges = UI.transparent(new FlowLayout(FlowLayout.LEFT, 0, 4));
        badges.add(new Badge(u.getRole().getDisplayName(), rc));
        badges.add(javax.swing.Box.createHorizontalStrut(6));
        boolean locked = u.isLocked(LocalDateTime.now());
        badges.add(new Badge(locked ? "Bloqueada hasta " + u.getLockedUntil().toLocalTime().withNano(0) : "Activa",
                locked ? Theme.CRITICAL : Theme.SUCCESS));
        badges.setAlignmentX(0f);
        names.add(badges);
        head.add(names, BorderLayout.CENTER);
        head.setAlignmentX(0f);
        detail.add(head);
        detail.add(UI.vgap(14));

        // acciones
        JPanel actions = UI.transparent(new GridLayout(1, 3, 8, 0));
        ModernButton unlock = new ModernButton("Desbloquear", Icons.Type.UNLOCK, ModernButton.Style.SECONDARY);
        unlock.setEnabled(locked || u.getConsecutiveFailures() > 0);
        unlock.addActionListener(e -> {
            sys.getAuth().unlockUser(u.getUsername());
            refresh();
            Toast.show(this, "Cuenta desbloqueada", u.getUsername() + " puede volver a iniciar sesión.", Theme.SUCCESS, Icons.Type.UNLOCK, 2500);
        });
        ModernButton pwd = new ModernButton("Contraseña", Icons.Type.KEY, ModernButton.Style.SECONDARY);
        pwd.addActionListener(e -> {
            if (UserFormDialog.showChangePassword(SwingUtilities.getWindowAncestor(this), sys.getAuth(), u.getUsername())) {
                refresh();
                Toast.show(this, "Contraseña actualizada", "Se generó un salt nuevo y se revocaron sus sesiones.", Theme.SUCCESS, Icons.Type.KEY, 3000);
            }
        });
        ModernButton del = new ModernButton("Eliminar", Icons.Type.TRASH, ModernButton.Style.DANGER);
        del.addActionListener(e -> {
            int ok = JOptionPane.showConfirmDialog(this, "¿Eliminar la cuenta '" + u.getUsername() + "'? Esta acción no se puede deshacer.",
                    "Eliminar usuario", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ok == JOptionPane.OK_OPTION) {
                sys.getAuth().deleteUser(u.getUsername());
                selectedUser = null;
                refresh();
            }
        });
        for (ModernButton mb : new ModernButton[]{unlock, pwd, del}) mb.setMargin(new Insets(0, 2, 0, 2));
        actions.add(unlock);
        actions.add(pwd);
        actions.add(del);
        actions.setAlignmentX(0f);
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        detail.add(actions);
        detail.add(UI.vgap(16));

        // credencial
        detail.add(section("Credencial almacenada", Icons.Type.HASH));
        detail.add(UI.vgap(8));
        detail.add(kv("Algoritmo", PasswordHasher.ALGORITHM + " · " + String.format("%,d", u.getIterations()) + " iteraciones"));
        detail.add(kv("Salt", PasswordHasher.SALT_BYTES * 8 + " bits aleatorios (SecureRandom)"));
        detail.add(kv("Texto plano", "nunca se almacena"));
        detail.add(UI.vgap(8));
        JTextField salt = UI.monoField(u.getSalt());
        detail.add(UI.field("Salt (Base64)", salt));
        detail.add(UI.vgap(8));
        JTextArea hash = UI.monoArea(2);
        hash.setText(u.getPasswordHash().substring(0, 32) + "\n" + u.getPasswordHash().substring(32));
        JComponent hashBox = UI.framed(hash);
        hashBox.setPreferredSize(new Dimension(300, 58));
        detail.add(UI.field("Hash SHA-256 (hex, 256 bits)", hashBox));
        detail.add(UI.vgap(18));

        // perfil
        detail.add(section("Perfil de comportamiento", Icons.Type.GLOBE));
        detail.add(UI.vgap(8));
        BehaviorProfile p = sys.getEngine().getProfile(u.getUsername());
        if (p == null || !p.hasHistory()) {
            detail.add(UI.dim("Sin historial: el primer acceso sumará riesgo por falta de referencia."));
        } else {
            detail.add(kv("Última IP de acceso", u.getLastLoginIp() == null ? "—" : u.getLastLoginIp()));
            detail.add(kv("Accesos exitosos", String.valueOf(p.getSuccessCount())));
            detail.add(kv("Última ubicación", p.getLastLocation() == null ? "-" : p.getLastLocation().display()));
            detail.add(kv("Último acceso", p.getLastSuccessReal() == null ? "-" : p.getLastSuccessReal().format(DT)));
            detail.add(UI.vgap(8));
            detail.add(UI.fieldLabel("IPs conocidas (HashSet)"));
            detail.add(chips(new ArrayList<>(p.getKnownIps()), Theme.CYAN, true));
            detail.add(UI.vgap(6));
            detail.add(UI.fieldLabel("Países"));
            detail.add(chips(new ArrayList<>(p.getKnownCountries()), Theme.PURPLE, false));
            detail.add(UI.vgap(6));
            detail.add(UI.fieldLabel("Dispositivos"));
            for (String d : p.getKnownDevices()) {
                JLabel l = UI.label(d, 12f, false, Theme.TEXT);
                l.setIcon(Icons.of(Icons.Type.DEVICE, 14, Theme.TEXT_DIM));
                l.setIconTextGap(8);
                l.setBorder(UI.pad(2, 2, 2, 0));
                l.setAlignmentX(0f);
                detail.add(l);
            }
            detail.add(UI.vgap(10));
            detail.add(UI.fieldLabel("Distribución horaria de accesos"));
            Charts.HourHistogram hist = new Charts.HourHistogram();
            hist.setData(p.getHourHistogram(), LocalDateTime.now().getHour());
            hist.setAlignmentX(0f);
            hist.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
            detail.add(hist);
            detail.add(UI.muted("Morado = franja nocturna · amarillo = hora actual"));
        }
        detail.revalidate();
        detail.repaint();
    }

    private JComponent section(String text, Icons.Type icon) {
        JLabel l = UI.label(text, 14f, true, Theme.TEXT);
        l.setIcon(Icons.of(icon, 16, Theme.ACCENT));
        l.setIconTextGap(8);
        l.setAlignmentX(0f);
        return l;
    }

    private JComponent kv(String k, String v) {
        JPanel p = UI.transparent(new BorderLayout(10, 0));
        p.add(UI.label(k, 12.5f, false, Theme.TEXT_DIM), BorderLayout.WEST);
        JLabel val = UI.label(v, 12.5f, true, Theme.TEXT);
        val.setHorizontalAlignment(JLabel.RIGHT);
        p.add(val, BorderLayout.CENTER);
        p.setBorder(UI.pad(3, 0, 3, 0));
        p.setAlignmentX(0f);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        return p;
    }

    private JComponent chips(List<String> items, Color c, boolean ips) {
        JPanel p = UI.transparent(new rba.ui.components.WrapLayout(FlowLayout.LEFT, 6, 6));
        for (String s : items) {
            String text = ips ? s + " · " + NetworkDirectory.lookup(s).location().city() : s;
            Badge b = new Badge(text, c);
            b.setFont(Theme.font(11.5f).deriveFont(Font.PLAIN));
            p.add(b);
        }
        p.setAlignmentX(0f);
        p.setBorder(UI.pad(0, -6, 0, 0));
        return p;
    }

    private static String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String s : parts) {
            if (!s.isEmpty() && sb.length() < 2) sb.append(Character.toUpperCase(s.charAt(0)));
        }
        return sb.isEmpty() ? "?" : sb.toString();
    }

    /** Modelo de la tabla de usuarios. */
    private class UserModel extends AbstractTableModel {
        private final String[] cols = {"Usuario", "Nombre", "Rol", "Estado", "Último acceso", "Hash SHA-256"};
        private List<User> users = new ArrayList<>();

        void reload() {
            users = sys.getUsers().findAll();
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return users.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }

        @Override
        public Object getValueAt(int r, int c) {
            User u = users.get(r);
            return switch (c) {
                case 0 -> u.getUsername();
                case 1 -> u.getFullName();
                case 2 -> u.getRole().getDisplayName();
                case 3 -> u.isLocked(LocalDateTime.now()) ? "Bloqueada"
                        : u.getConsecutiveFailures() > 0 ? "Fallos: " + u.getConsecutiveFailures() : "Activa";
                case 4 -> u.getLastLogin() == null ? "—" : u.getLastLogin().format(DT);
                default -> u.getPasswordHash().substring(0, 16) + "…";
            };
        }
    }
}
