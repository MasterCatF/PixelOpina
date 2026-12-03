package rba.ui.panels;

import rba.model.Role;
import rba.security.PasswordPolicy;
import rba.service.AuthenticationService;
import rba.ui.Theme;
import rba.ui.components.Charts;
import rba.ui.components.Icons;
import rba.ui.components.ModernButton;
import rba.ui.components.RoundedPanel;
import rba.ui.components.UI;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.Arrays;
import java.util.List;

/** Diálogo para crear usuarios o cambiar contraseñas, con medidor de fortaleza en vivo. */
public class UserFormDialog extends JDialog {

    private static final List<String> RULES = List.of(
            "Mínimo " + PasswordPolicy.MIN_LENGTH + " caracteres", "Al menos una mayúscula", "Al menos una minúscula",
            "Al menos un número", "Al menos un símbolo", "Es una contraseña muy común");

    private final AuthenticationService auth;
    private final String existingUser;
    private final JTextField userField = UI.textField(18);
    private final JTextField nameField = UI.textField(18);
    private final JComboBox<Role> roleCombo = UI.combo(Role.values());
    private final JPasswordField pass = UI.passwordField(18);
    private final JPasswordField confirm = UI.passwordField(18);
    private final Charts.StrengthBar strength = new Charts.StrengthBar();
    private final JLabel strengthLabel = UI.label(" ", 12f, true, Theme.TEXT_DIM);
    private final JPanel checklist = UI.transparent(new GridLayout(3, 2, 8, 4));
    private final JLabel error = UI.label(" ", 12f, false, Theme.DANGER);
    private boolean saved;

    /** @return true si se guardaron los cambios */
    public static boolean showNewUser(Window owner, AuthenticationService auth) {
        UserFormDialog d = new UserFormDialog(owner, auth, null);
        d.setVisible(true);
        return d.saved;
    }

    public static boolean showChangePassword(Window owner, AuthenticationService auth, String username) {
        UserFormDialog d = new UserFormDialog(owner, auth, username);
        d.setVisible(true);
        return d.saved;
    }

    private UserFormDialog(Window owner, AuthenticationService auth, String existingUser) {
        super(owner, existingUser == null ? "Nuevo usuario" : "Cambiar contraseña", ModalityType.APPLICATION_MODAL);
        this.auth = auth;
        this.existingUser = existingUser;
        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0));

        RoundedPanel root = new RoundedPanel(new BorderLayout(0, 16));
        root.setBackground(new Color(0x111B2E));
        root.border(Theme.BORDER_LIGHT).accent(Theme.ACCENT).radius(20);
        root.setBorder(UI.pad(22, 26, 22, 26));

        JLabel title = UI.label(existingUser == null ? "Registrar nuevo usuario" : "Cambiar contraseña de " + existingUser, 18f, true, Theme.TEXT);
        title.setIcon(Icons.of(existingUser == null ? Icons.Type.USER : Icons.Type.KEY, 22, Theme.ACCENT));
        title.setIconTextGap(10);
        JPanel head = UI.vbox();
        head.add(title);
        JLabel sub = UI.dim("La contraseña se guardará como SHA-256(salt + contraseña) × 10.000 iteraciones");
        sub.setBorder(UI.pad(6, 0, 0, 0));
        head.add(sub);
        root.add(head, BorderLayout.NORTH);

        JPanel body = UI.vbox();
        if (existingUser == null) {
            JPanel r1 = UI.transparent(new GridLayout(1, 2, 12, 0));
            r1.add(UI.field("Usuario", userField));
            r1.add(UI.field("Rol", roleCombo));
            r1.setAlignmentX(0f);
            body.add(r1);
            body.add(UI.vgap(10));
            body.add(UI.field("Nombre completo", nameField));
            body.add(UI.vgap(10));
        }
        JPanel r2 = UI.transparent(new GridLayout(1, 2, 12, 0));
        r2.add(UI.field("Contraseña", pass));
        r2.add(UI.field("Confirmar contraseña", confirm));
        r2.setAlignmentX(0f);
        body.add(r2);
        body.add(UI.vgap(12));
        JPanel sRow = UI.transparent(new BorderLayout(12, 0));
        sRow.add(strength, BorderLayout.CENTER);
        strengthLabel.setPreferredSize(new Dimension(90, 20));
        sRow.add(strengthLabel, BorderLayout.EAST);
        sRow.setAlignmentX(0f);
        sRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        body.add(sRow);
        body.add(UI.vgap(10));
        checklist.setAlignmentX(0f);
        body.add(checklist);
        body.add(UI.vgap(8));
        error.setAlignmentX(0f);
        body.add(error);
        root.add(body, BorderLayout.CENTER);

        ModernButton cancel = new ModernButton("Cancelar", ModernButton.Style.GHOST);
        ModernButton ok = new ModernButton(existingUser == null ? "Crear usuario" : "Guardar", Icons.Type.CHECK, ModernButton.Style.PRIMARY);
        cancel.addActionListener(e -> dispose());
        ok.addActionListener(e -> save());
        JPanel actions = UI.transparent(new GridLayout(1, 2, 10, 0));
        actions.add(cancel);
        actions.add(ok);
        JPanel south = UI.transparent(new BorderLayout());
        south.add(actions, BorderLayout.EAST);
        root.add(south, BorderLayout.SOUTH);

        DocumentListener dl = new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { updateStrength(); }
            public void removeUpdate(DocumentEvent e) { updateStrength(); }
            public void changedUpdate(DocumentEvent e) { }
        };
        pass.getDocument().addDocumentListener(dl);
        roleCombo.setSelectedItem(Role.USER);
        confirm.addActionListener(e -> save());
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        setContentPane(root);
        updateStrength();
        pack();
        setSize(Math.max(560, getWidth()), getHeight());
        setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 20, 20));
        setLocationRelativeTo(owner);
    }

    private void updateStrength() {
        char[] p = pass.getPassword();
        PasswordPolicy.Strength s = PasswordPolicy.evaluate(p);
        boolean empty = p.length == 0;
        Arrays.fill(p, '\0');
        strength.setScore(empty ? -1 : s.score());
        strengthLabel.setText(empty ? " " : s.label());
        strengthLabel.setForeground(Charts.StrengthBar.colorFor(s.score()));
        checklist.removeAll();
        for (String rule : RULES) {
            boolean bad = s.issues().contains(rule);
            boolean commonRule = rule.startsWith("Es una");
            boolean ok = !bad && !empty;
            String text = commonRule ? "No es una contraseña común" : rule;
            if (commonRule) ok = !bad && !empty;
            JLabel l = UI.label(text, 12f, false, ok ? Theme.TEXT : Theme.TEXT_MUTED);
            l.setIcon(Icons.of(ok ? Icons.Type.CHECK : Icons.Type.CROSS, 13, ok ? Theme.SUCCESS : Theme.TEXT_MUTED));
            l.setIconTextGap(6);
            checklist.add(l);
        }
        checklist.revalidate();
        checklist.repaint();
    }

    private void save() {
        char[] p = pass.getPassword();
        char[] c = confirm.getPassword();
        try {
            if (!Arrays.equals(p, c)) {
                error.setText("Las contraseñas no coinciden.");
                return;
            }
            if (existingUser == null) {
                auth.registerUser(userField.getText(), nameField.getText(), (Role) roleCombo.getSelectedItem(), p);
            } else {
                auth.changePassword(existingUser, p);
            }
            saved = true;
            dispose();
        } catch (IllegalArgumentException ex) {
            error.setText("<html>" + ex.getMessage().replace("\n", "<br>") + "</html>");
            pack();
            setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 20, 20));
        } finally {
            Arrays.fill(p, '\0');
            Arrays.fill(c, '\0');
        }
    }
}
