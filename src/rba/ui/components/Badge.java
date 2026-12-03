package rba.ui.components;

import rba.ui.Theme;

import javax.swing.JLabel;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

/** Etiqueta tipo "pill" con fondo translúcido del color indicado. */
public class Badge extends JLabel {

    private Color color;

    public Badge(String text, Color color) {
        super(text, SwingConstants.CENTER);
        this.color = color;
        setFont(Theme.bold(11.5f));
        setForeground(Theme.mix(color, Color.WHITE, 0.25));
        setOpaque(false);
    }

    public void set(String text, Color c) {
        setText(text);
        this.color = c;
        setForeground(Theme.mix(c, Color.WHITE, 0.25));
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(d.width + 20 + (getIcon() != null ? 4 : 0), Math.max(24, d.height + 8));
    }

    @Override
    public Dimension getMaximumSize() { return getPreferredSize(); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hints(g);
        int h = getHeight();
        g.setColor(Theme.alpha(color, 45));
        g.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, h - 1, h, h));
        g.setColor(Theme.alpha(color, 120));
        g.draw(new RoundRectangle2D.Double(0, 0, getWidth() - 1, h - 1, h, h));
        g.dispose();
        super.paintComponent(g0);
    }
}
