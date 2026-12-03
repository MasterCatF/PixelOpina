package rba.ui.components;

import rba.ui.Theme;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.geom.RoundRectangle2D;

/** Panel con esquinas redondeadas, borde sutil y franja de acento opcional. */
public class RoundedPanel extends JPanel {

    private int radius = 16;
    private Color borderColor = Theme.BORDER;
    private Color accent;
    private boolean glow;

    public RoundedPanel() {
        this(null);
    }

    public RoundedPanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        setBackground(Theme.CARD);
    }

    public RoundedPanel radius(int r) { this.radius = r; repaint(); return this; }
    public RoundedPanel border(Color c) { this.borderColor = c; repaint(); return this; }
    public RoundedPanel accent(Color c) { this.accent = c; repaint(); return this; }
    public RoundedPanel glow(boolean g) { this.glow = g; repaint(); return this; }

    public void setAccent(Color c) { accent(c); }
    public void setBorderColor(Color c) { border(c); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hints(g);
        int w = getWidth(), h = getHeight();
        if (glow && accent != null) {
            for (int i = 4; i >= 1; i--) {
                g.setColor(Theme.alpha(accent, 10 * (5 - i)));
                g.fill(new RoundRectangle2D.Double(-i + 1, -i + 1, w + 2 * i - 2, h + 2 * i - 2, radius + i, radius + i));
            }
        }
        RoundRectangle2D shape = new RoundRectangle2D.Double(0, 0, w - 1, h - 1, radius, radius);
        Color bg = getBackground();
        g.setPaint(new GradientPaint(0, 0, Theme.mix(bg, Color.WHITE, 0.025), 0, h, bg));
        g.fill(shape);
        if (accent != null) {
            g.setClip(shape);
            g.setPaint(new GradientPaint(0, 0, Theme.alpha(accent, 40), 0, Math.min(h, 90), Theme.alpha(accent, 0)));
            g.fillRect(0, 0, w, Math.min(h, 90));
            g.setColor(accent);
            g.fillRect(0, 0, w, 3);
            g.setClip(null);
        }
        if (borderColor != null) {
            g.setColor(borderColor);
            g.draw(shape);
        }
        g.dispose();
    }
}
