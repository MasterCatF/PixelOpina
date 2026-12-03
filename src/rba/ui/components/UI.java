package rba.ui.components;

import rba.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.SwingConstants;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.text.JTextComponent;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Fábrica de componentes estilizados con el tema oscuro. */
public final class UI {

    private UI() { }

    // ================================================================= etiquetas

    public static JLabel label(String text, float size, boolean bold, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(bold ? Theme.bold(size) : Theme.font(size));
        l.setForeground(color);
        return l;
    }

    public static JLabel title(String text) { return label(text, 15f, true, Theme.TEXT); }
    public static JLabel dim(String text) { return label(text, 12.5f, false, Theme.TEXT_DIM); }
    public static JLabel muted(String text) { return label(text, 11.5f, false, Theme.TEXT_MUTED); }

    public static JLabel fieldLabel(String text) {
        JLabel l = label(text.toUpperCase(), 10.5f, true, Theme.TEXT_DIM);
        l.setBorder(BorderFactory.createEmptyBorder(0, 2, 5, 0));
        return l;
    }

    /** Área de texto de solo lectura que se ajusta al ancho (para párrafos). */
    public static JTextArea paragraph(String text, Color color, float size) {
        JTextArea a = new JTextArea(text);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setEditable(false);
        a.setFocusable(false);
        a.setOpaque(false);
        a.setForeground(color);
        a.setFont(Theme.font(size));
        a.setBorder(null);
        a.setAlignmentX(0f);
        noAutoScroll(a);
        return a;
    }

    // ================================================================= campos

    /** Borde redondeado que cambia de color al recibir el foco. */
    public static class RoundBorder extends AbstractBorder {
        private final JComponent owner;
        private final int pad;

        public RoundBorder(JComponent owner, int pad) {
            this.owner = owner;
            this.pad = pad;
        }

        @Override
        public void paintBorder(Component c, Graphics g0, int x, int y, int w, int h) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.hints(g);
            boolean focus = owner.hasFocus();
            if (focus) {
                g.setColor(Theme.alpha(Theme.ACCENT, 50));
                g.draw(new RoundRectangle2D.Double(x, y, w - 1, h - 1, 12, 12));
            }
            g.setColor(focus ? Theme.ACCENT : Theme.BORDER_LIGHT);
            g.draw(new RoundRectangle2D.Double(x + 1, y + 1, w - 3, h - 3, 10, 10));
            g.dispose();
        }

        @Override public Insets getBorderInsets(Component c) { return new Insets(pad, pad + 4, pad, pad + 4); }
        @Override public Insets getBorderInsets(Component c, Insets i) {
            i.set(pad, pad + 4, pad, pad + 4);
            return i;
        }
    }

    public static <T extends JTextComponent> T styleField(T f) {
        f.setBackground(Theme.INPUT);
        f.setForeground(Theme.TEXT);
        f.setCaretColor(Theme.CYAN);
        f.setSelectionColor(Theme.alpha(Theme.ACCENT, 120));
        f.setSelectedTextColor(Color.WHITE);
        f.setFont(Theme.font(13.5f));
        f.setBorder(new RoundBorder(f, 8));
        f.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { f.repaint(); }
            @Override public void focusLost(FocusEvent e) { f.repaint(); }
        });
        return f;
    }

    public static JTextField textField(int cols) { return styleField(new JTextField(cols)); }

    public static JPasswordField passwordField(int cols) {
        JPasswordField p = styleField(new JPasswordField(cols));
        p.setEchoChar('●');
        return p;
    }

    public static JTextField monoField(String text) {
        JTextField f = styleField(new JTextField(text));
        f.setFont(Theme.mono(12.5f));
        f.setEditable(false);
        f.setForeground(Theme.CYAN);
        return f;
    }

    public static JTextArea monoArea(int rows) {
        JTextArea a = new JTextArea(rows, 20);
        a.setEditable(false);
        a.setLineWrap(true);
        a.setWrapStyleWord(false);
        a.setBackground(Theme.INPUT);
        a.setForeground(Theme.CYAN);
        a.setFont(Theme.mono(12.5f));
        a.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        noAutoScroll(a);
        return a;
    }

    /** Envuelve un área de texto con borde redondeado. */
    public static JComponent framed(JComponent inner) {
        RoundedPanel p = new RoundedPanel(new BorderLayout());
        p.setBackground(Theme.INPUT);
        p.border(Theme.BORDER_LIGHT).radius(12);
        p.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        inner.setOpaque(false);
        p.add(inner);
        p.setAlignmentX(0f);
        return p;
    }

    public static void styleSpinner(JSpinner s) {
        s.setBorder(new RoundBorder(s, 4));
        s.setBackground(Theme.INPUT);
        JComponent ed = s.getEditor();
        if (ed instanceof JSpinner.DefaultEditor de) {
            JTextField tf = de.getTextField();
            tf.setBackground(Theme.INPUT);
            tf.setForeground(Theme.TEXT);
            tf.setCaretColor(Theme.CYAN);
            tf.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
            tf.setFont(Theme.font(13.5f));
            tf.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { s.repaint(); }
                @Override public void focusLost(FocusEvent e) { s.repaint(); }
            });
        }
        for (Component c : s.getComponents()) {
            if (c instanceof JButton b) {
                b.setBackground(Theme.CARD_HOVER);
                b.setBorder(BorderFactory.createEmptyBorder());
            }
        }
    }

    // ================================================================= combos

    public static <T> JComboBox<T> combo(T[] items) {
        JComboBox<T> c = new JComboBox<>(items);
        styleCombo(c);
        return c;
    }

    public static <T> void styleCombo(JComboBox<T> c) {
        c.setUI(new DarkComboUI());
        c.setBackground(Theme.INPUT);
        c.setForeground(Theme.TEXT);
        c.setFont(Theme.font(13.5f));
        c.setBorder(new RoundBorder(c, 5));
        c.setMaximumRowCount(14);
        c.setRenderer(listRenderer(c.getRenderer()));
        if (c.isEditable() && c.getEditor().getEditorComponent() instanceof JTextField tf) {
            tf.setBackground(Theme.INPUT);
            tf.setForeground(Theme.TEXT);
            tf.setCaretColor(Theme.CYAN);
            tf.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
            tf.setFont(Theme.font(13.5f));
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> ListCellRenderer<? super T> listRenderer(ListCellRenderer<? super T> base) {
        return (ListCellRenderer<? super T>) new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
                l.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
                l.setBackground(selected ? Theme.ACCENT_DARK : Theme.INPUT);
                l.setForeground(selected ? Color.WHITE : Theme.TEXT);
                if (index == -1) {
                    l.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
                    l.setBackground(Theme.INPUT);
                    l.setForeground(Theme.TEXT);
                }
                return l;
            }
        };
    }

    public static class DarkComboUI extends BasicComboBoxUI {
        @Override
        protected JButton createArrowButton() {
            JButton b = new JButton() {
                @Override protected void paintComponent(Graphics g0) {
                    Graphics2D g = (Graphics2D) g0.create();
                    Theme.hints(g);
                    int cx = getWidth() / 2, cy = getHeight() / 2;
                    Path2D p = new Path2D.Double();
                    p.moveTo(cx - 4, cy - 2); p.lineTo(cx, cy + 2.5); p.lineTo(cx + 4, cy - 2);
                    g.setColor(Theme.TEXT_DIM);
                    g.setStroke(new java.awt.BasicStroke(1.8f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                    g.draw(p);
                    g.dispose();
                }
            };
            b.setBorder(BorderFactory.createEmptyBorder());
            b.setContentAreaFilled(false);
            b.setFocusPainted(false);
            b.setOpaque(false);
            return b;
        }

        @Override
        public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
            g.setColor(Theme.INPUT);
            g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
        }

        @Override
        protected javax.swing.plaf.basic.ComboPopup createPopup() {
            javax.swing.plaf.basic.BasicComboPopup p = new javax.swing.plaf.basic.BasicComboPopup(comboBox);
            p.setBorder(BorderFactory.createLineBorder(Theme.BORDER_LIGHT));
            for (Component c : p.getComponents()) {
                if (c instanceof JScrollPane sp) styleScrollBars(sp);
            }
            return p;
        }
    }

    // ================================================================= slider

    public static void styleSlider(javax.swing.JSlider s, Color accent) {
        s.setOpaque(false);
        s.setFocusable(false);
        s.setUI(new javax.swing.plaf.basic.BasicSliderUI(s) {
            @Override public void paintTrack(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.hints(g);
                int y = trackRect.y + trackRect.height / 2 - 3;
                g.setColor(Theme.INPUT);
                g.fill(new RoundRectangle2D.Double(trackRect.x, y, trackRect.width, 6, 6, 6));
                int fill = thumbRect.x + thumbRect.width / 2 - trackRect.x;
                g.setColor(accent);
                g.fill(new RoundRectangle2D.Double(trackRect.x, y, fill, 6, 6, 6));
                g.dispose();
            }
            @Override public void paintThumb(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.hints(g);
                int d = 16;
                int x = thumbRect.x + (thumbRect.width - d) / 2, y = thumbRect.y + (thumbRect.height - d) / 2;
                g.setColor(Theme.alpha(accent, 60));
                g.fillOval(x - 3, y - 3, d + 6, d + 6);
                g.setColor(Color.WHITE);
                g.fillOval(x, y, d, d);
                g.setColor(accent);
                g.fillOval(x + 4, y + 4, d - 8, d - 8);
                g.dispose();
            }
            @Override public void paintFocus(Graphics g) { }
            @Override protected Dimension getThumbSize() { return new Dimension(20, 20); }
        });
    }

    // ================================================================= scroll

    public static JScrollPane scroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setViewportBorder(null);
        styleScrollBars(sp);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        return sp;
    }

    /** Scroll solo vertical: el contenido se ajusta al ancho visible. */
    public static JScrollPane vscroll(JComponent c) {
        ScrollPage page = new ScrollPage(new BorderLayout()) {
            @Override public boolean getScrollableTracksViewportHeight() { return false; }
        };
        page.add(c, BorderLayout.NORTH);
        JScrollPane sp = scroll(page);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return sp;
    }

    public static void styleScrollBars(JScrollPane sp) {
        for (JScrollBar bar : new JScrollBar[]{sp.getVerticalScrollBar(), sp.getHorizontalScrollBar()}) {
            if (bar == null) continue;
            bar.setUI(new DarkScrollBarUI());
            bar.setPreferredSize(new Dimension(10, 10));
            bar.setOpaque(false);
        }
        sp.setCorner(JScrollPane.UPPER_RIGHT_CORNER, filler());
    }

    private static JComponent filler() {
        JPanel p = new JPanel();
        p.setBackground(Theme.SURFACE);
        return p;
    }

    public static class DarkScrollBarUI extends BasicScrollBarUI {
        @Override protected void configureScrollBarColors() {
            thumbColor = Theme.BORDER_LIGHT;
            trackColor = Theme.alpha(Theme.BG, 0);
        }
        @Override protected JButton createDecreaseButton(int o) { return zero(); }
        @Override protected JButton createIncreaseButton(int o) { return zero(); }
        private JButton zero() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) { }
        @Override protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
            if (r.isEmpty()) return;
            Graphics2D g = (Graphics2D) g0.create();
            Theme.hints(g);
            g.setColor(isThumbRollover() ? Theme.TEXT_MUTED : Theme.BORDER_LIGHT);
            boolean vertical = ((JScrollBar) c).getOrientation() == JScrollBar.VERTICAL;
            if (vertical) g.fill(new RoundRectangle2D.Double(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 6, 6));
            else g.fill(new RoundRectangle2D.Double(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 6, 6));
            g.dispose();
        }
    }

    // ================================================================= tablas

    public static void styleTable(JTable t) {
        t.setBackground(Theme.CARD);
        t.setForeground(Theme.TEXT);
        t.setFont(Theme.font(12.5f));
        t.setRowHeight(34);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setGridColor(Theme.alpha(Theme.BORDER, 160));
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setSelectionBackground(Theme.alpha(Theme.ACCENT, 70));
        t.setSelectionForeground(Theme.TEXT);
        t.setFillsViewportHeight(true);
        t.setFocusable(true);
        t.setAutoCreateRowSorter(false);
        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(h.getPreferredSize().width, 36));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean sel, boolean foc, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, sel, foc, row, col);
                l.setText(value == null ? "" : value.toString().toUpperCase());
                l.setFont(Theme.bold(10.5f));
                l.setForeground(Theme.TEXT_DIM);
                l.setBackground(Theme.SURFACE);
                l.setOpaque(true);
                l.setHorizontalAlignment(SwingConstants.LEFT);
                l.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_LIGHT),
                        BorderFactory.createEmptyBorder(0, 12, 0, 8)));
                return l;
            }
        });
        t.setDefaultRenderer(Object.class, new CellRenderer());
        t.setDefaultRenderer(Integer.class, new CellRenderer());
        t.setDefaultRenderer(Number.class, new CellRenderer());
        t.setDefaultRenderer(Long.class, new CellRenderer());
    }

    /** Renderizador base: filas alternas, padding y selección suave. */
    public static class CellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean sel, boolean foc, int row, int col) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, sel, false, row, col);
            l.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 8));
            l.setFont(Theme.font(12.5f));
            l.setHorizontalAlignment(SwingConstants.LEFT);
            if (!sel) {
                l.setBackground(row % 2 == 0 ? Theme.CARD : Theme.mix(Theme.CARD, Theme.SURFACE, 0.6));
                l.setForeground(Theme.TEXT);
            }
            return l;
        }
    }

    /** Renderizador que pinta una "pill" de color según el texto. */
    public static class PillRenderer extends CellRenderer {
        private final java.util.function.Function<Object, Color> colorFn;
        private Color pill;
        private String text;

        public PillRenderer(java.util.function.Function<Object, Color> colorFn) { this.colorFn = colorFn; }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean sel, boolean foc, int row, int col) {
            super.getTableCellRendererComponent(table, value, sel, foc, row, col);
            pill = colorFn.apply(value);
            text = value == null ? "" : value.toString();
            setText("");
            return this;
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            if (text == null || text.isEmpty() || pill == null) return;
            Graphics2D g = (Graphics2D) g0.create();
            Theme.hints(g);
            g.setFont(Theme.bold(11f));
            java.awt.FontMetrics fm = g.getFontMetrics();
            int max = getWidth() - 34;
            String text = this.text;
            if (fm.stringWidth(text) > max) {
                while (text.length() > 1 && fm.stringWidth(text + "…") > max) text = text.substring(0, text.length() - 1);
                text = text + "…";
            }
            int tw = fm.stringWidth(text);
            int ph = 22, pw = tw + 20;
            int y = (getHeight() - ph) / 2;
            g.setColor(Theme.alpha(pill, 45));
            g.fill(new RoundRectangle2D.Double(10, y, pw, ph, ph, ph));
            g.setColor(Theme.alpha(pill, 130));
            g.draw(new RoundRectangle2D.Double(10, y, pw, ph, ph, ph));
            g.setColor(Theme.mix(pill, Color.WHITE, 0.3));
            g.drawString(text, 20, y + ph / 2 + g.getFontMetrics().getAscent() / 2 - 2);
            g.dispose();
        }
    }

    /** Envuelve una tabla en un panel redondeado con scroll. */
    public static JComponent tableCard(JTable t) {
        JScrollPane sp = new JScrollPane(t);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(Theme.CARD);
        sp.setBackground(Theme.CARD);
        styleScrollBars(sp);
        RoundedPanel p = new RoundedPanel(new BorderLayout());
        p.radius(14);
        p.setBorder(BorderFactory.createEmptyBorder(1, 1, 6, 1));
        p.add(sp);
        return p;
    }

    // ================================================================= layout

    /** Tarjeta con título, subtítulo opcional y acciones a la derecha. */
    public static RoundedPanel card(String title, String subtitle, JComponent content, JComponent... actions) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 14));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 18, 18));
        if (title != null) {
            JPanel head = new JPanel(new BorderLayout(10, 0));
            head.setOpaque(false);
            JPanel texts = new JPanel();
            texts.setOpaque(false);
            texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
            JLabel t = title(title);
            t.setAlignmentX(0f);
            texts.add(t);
            if (subtitle != null) {
                JLabel s = muted(subtitle);
                s.setAlignmentX(0f);
                s.setBorder(BorderFactory.createEmptyBorder(3, 0, 0, 0));
                texts.add(s);
            }
            head.add(texts, BorderLayout.CENTER);
            if (actions.length > 0) {
                JPanel act = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
                act.setOpaque(false);
                for (JComponent a : actions) act.add(a);
                head.add(act, BorderLayout.EAST);
            }
            card.add(head, BorderLayout.NORTH);
        }
        if (content != null) card.add(content, BorderLayout.CENTER);
        return card;
    }

    /** Encabezado de página: título grande + descripción. */
    public static JComponent pageHeader(String title, String subtitle, JComponent... right) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        JLabel t = label(title, 24f, true, Theme.TEXT);
        JLabel s = label(subtitle, 13f, false, Theme.TEXT_DIM);
        s.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        texts.add(t);
        texts.add(s);
        p.add(texts, BorderLayout.CENTER);
        if (right.length > 0) {
            JPanel r = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
            r.setOpaque(false);
            for (JComponent c : right) r.add(c);
            p.add(r, BorderLayout.EAST);
        }
        return p;
    }

    public static JPanel transparent(java.awt.LayoutManager lm) {
        JPanel p = new JPanel(lm);
        p.setOpaque(false);
        return p;
    }

    public static JPanel vbox() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    public static Component vgap(int h) { return Box.createVerticalStrut(h); }

    /** Fila "etiqueta / campo" apilada verticalmente. */
    public static JPanel field(String label, JComponent comp) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(fieldLabel(label), BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        p.setAlignmentX(0f);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }

    /** Evita que el área de texto desplace la página al cambiar su contenido. */
    public static void noAutoScroll(JTextComponent t) {
        if (t.getCaret() instanceof javax.swing.text.DefaultCaret dc) dc.setUpdatePolicy(javax.swing.text.DefaultCaret.NEVER_UPDATE);
    }

    public static Border pad(int t, int l, int b, int r) { return BorderFactory.createEmptyBorder(t, l, b, r); }

    /** Panel desplazable que se ajusta al ancho del viewport y rellena el alto si sobra espacio. */
    public static class ScrollPage extends JPanel implements javax.swing.Scrollable {
        public ScrollPage(java.awt.LayoutManager lm) {
            super(lm);
            setOpaque(false);
        }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 18; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 160; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof javax.swing.JViewport v && v.getHeight() > getPreferredSize().height;
        }
    }

    /** Crea una página desplazable con el contenido dado. */
    public static JScrollPane page(JComponent content) {
        ScrollPage p = new ScrollPage(new BorderLayout());
        p.add(content);
        JScrollPane sp = scroll(p);
        sp.getViewport().setOpaque(false);
        return sp;
    }

    /** Línea separadora horizontal fina. */
    public static JComponent separator() {
        JComponent s = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(Theme.BORDER);
                g.fillRect(0, getHeight() / 2, getWidth(), 1);
            }
        };
        s.setPreferredSize(new Dimension(10, 13));
        s.setMaximumSize(new Dimension(Integer.MAX_VALUE, 13));
        s.setAlignmentX(0f);
        return s;
    }
}
