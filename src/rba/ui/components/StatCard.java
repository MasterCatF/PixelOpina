package rba.ui.components;

import rba.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

/** Tarjeta de métrica: título, valor grande, pie descriptivo e icono en la esquina. */
public class StatCard extends RoundedPanel {

    private final JLabel value = new JLabel("0");
    private final JLabel footer = new JLabel(" ");

    public StatCard(String title, Icons.Type icon, Color accent) {
        super(new BorderLayout(0, 2));
        accent(accent);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 14));

        JComponent iconBox = new JComponent() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.hints(g);
                g.setColor(Theme.alpha(accent, 40));
                g.fill(new RoundRectangle2D.Double(0, 0, 34, 34, 10, 10));
                Icons.of(icon, 18, accent).paintIcon(this, g, 8, 8);
                g.dispose();
            }
        };
        iconBox.setPreferredSize(new Dimension(34, 34));

        JLabel t = new JLabel(title.toUpperCase());
        t.setFont(Theme.bold(10.5f));
        t.setForeground(Theme.TEXT_DIM);
        value.setFont(Theme.bold(28f));
        value.setForeground(Theme.TEXT);
        footer.setFont(Theme.font(11.5f));
        footer.setForeground(Theme.TEXT_MUTED);

        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setOpaque(false);
        JPanel tWrap = new JPanel(new BorderLayout());
        tWrap.setOpaque(false);
        tWrap.add(t, BorderLayout.NORTH);
        top.add(tWrap, BorderLayout.CENTER);
        top.add(iconBox, BorderLayout.EAST);

        add(top, BorderLayout.NORTH);
        add(value, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }

    public void setValue(String v) { value.setText(v); }
    public void setFooter(String f) { footer.setText(f); }
}
