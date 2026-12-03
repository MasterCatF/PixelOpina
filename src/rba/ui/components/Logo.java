package rba.ui.components;

import rba.ui.Theme;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;

/** Logotipo vectorial (escudo con candado) usado en la barra lateral, splash e icono de ventana. */
public class Logo extends JComponent {

    private final int size;

    public Logo(int size) {
        this.size = size;
        setPreferredSize(new Dimension(size, size));
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        paint(g, size);
        g.dispose();
    }

    public static void paint(Graphics2D g, int size) {
        Theme.hints(g);
        double s = size / 48.0;
        g.scale(s, s);
        Path2D shield = new Path2D.Double();
        shield.moveTo(24, 3);
        shield.lineTo(41, 9);
        shield.lineTo(41, 22);
        shield.curveTo(41, 33, 33.5, 41.5, 24, 45);
        shield.curveTo(14.5, 41.5, 7, 33, 7, 22);
        shield.lineTo(7, 9);
        shield.closePath();
        g.setPaint(new GradientPaint(7, 3, Theme.CYAN, 41, 45, Theme.ACCENT_DARK));
        g.fill(shield);
        g.setColor(new Color(255, 255, 255, 60));
        g.setStroke(new BasicStroke(1.2f));
        g.draw(shield);
        // candado
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawArc(18, 14, 12, 14, 0, 180);
        g.fillRoundRect(15, 21, 18, 14, 5, 5);
        g.setColor(Theme.ACCENT_DARK);
        g.fillOval(22, 25, 4, 4);
        g.fillRect(23, 28, 2, 4);
    }

    public static BufferedImage image(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        paint(g, size);
        g.dispose();
        return img;
    }
}
