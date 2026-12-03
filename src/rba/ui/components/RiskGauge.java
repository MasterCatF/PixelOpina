package rba.ui.components;

import rba.model.RiskLevel;
import rba.ui.Theme;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;

/** Medidor semicircular animado del puntaje de riesgo (0-100). */
public class RiskGauge extends JComponent {

    private double shown;
    private int target;
    private boolean empty = true;
    private int mfaThreshold = 30;
    private int blockThreshold = 75;
    private final Timer timer;

    public RiskGauge() {
        setPreferredSize(new Dimension(300, 190));
        setOpaque(false);
        timer = new Timer(16, e -> {
            shown += (target - shown) * 0.12;
            if (Math.abs(target - shown) < 0.3) {
                shown = target;
                ((Timer) e.getSource()).stop();
            }
            repaint();
        });
    }

    public void setThresholds(int mfa, int block) {
        this.mfaThreshold = mfa;
        this.blockThreshold = block;
        repaint();
    }

    public void setScore(int score) {
        empty = false;
        target = Math.max(0, Math.min(100, score));
        timer.restart();
    }

    public void reset() {
        empty = true;
        target = 0;
        shown = 0;
        repaint();
    }

    private static Color colorAt(double v) {
        if (v < 30) return Theme.mix(Theme.SUCCESS, Theme.WARNING, v / 30.0 * 0.4);
        if (v < 60) return Theme.mix(Theme.WARNING, Theme.DANGER, (v - 30) / 30.0 * 0.5);
        if (v < 85) return Theme.mix(Theme.WARNING, Theme.DANGER, 0.5 + (v - 60) / 25.0 * 0.5);
        return Theme.mix(Theme.DANGER, Theme.CRITICAL, (v - 85) / 15.0);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hints(g);
        int w = getWidth(), h = getHeight();
        int stroke = 18;
        int d = Math.min(w - 40, (h - 30) * 2);
        int cx = w / 2;
        int cy = 18 + d / 2;
        double x = cx - d / 2.0, y = cy - d / 2.0;

        // halo
        Color cur = empty ? Theme.TEXT_MUTED : colorAt(shown);
        if (!empty) {
            g.setPaint(new RadialGradientPaint(cx, cy, d / 2f, new float[]{0f, 1f},
                    new Color[]{Theme.alpha(cur, 45), Theme.alpha(cur, 0)}));
            g.fill(new Ellipse2D.Double(x, y, d, d));
        }

        // pista
        g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.INPUT);
        g.draw(new Arc2D.Double(x, y, d, d, 0, 180, Arc2D.OPEN));

        // zonas
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        double inner = d + stroke + 10;
        double ix = cx - inner / 2, iy = cy - inner / 2;
        drawZone(g, ix, iy, inner, 0, mfaThreshold, Theme.SUCCESS);
        drawZone(g, ix, iy, inner, mfaThreshold, blockThreshold, Theme.WARNING);
        drawZone(g, ix, iy, inner, blockThreshold, 100, Theme.DANGER);

        // arco de valor con degradado por segmentos
        if (!empty && shown > 0.5) {
            g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int steps = (int) Math.max(1, shown);
            for (int i = 0; i < steps; i++) {
                double from = i, to = Math.min(shown, i + 1.5);
                g.setColor(colorAt(i));
                g.draw(new Arc2D.Double(x, y, d, d, 180 - from * 1.8, -(to - from) * 1.8, Arc2D.OPEN));
            }
        }

        // marcas
        g.setStroke(new BasicStroke(1.5f));
        g.setFont(Theme.font(10.5f));
        for (int v = 0; v <= 100; v += 10) {
            double a = Math.toRadians(180 - v * 1.8);
            double r1 = d / 2.0 - stroke / 2.0 - 6, r2 = r1 - (v % 50 == 0 ? 9 : 5);
            g.setColor(Theme.alpha(Theme.TEXT_DIM, v % 50 == 0 ? 200 : 110));
            g.draw(new Line2D.Double(cx + Math.cos(a) * r1, cy - Math.sin(a) * r1, cx + Math.cos(a) * r2, cy - Math.sin(a) * r2));
        }

        // aguja
        double a = Math.toRadians(180 - shown * 1.8);
        double len = d / 2.0 - stroke - 14;
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(empty ? Theme.TEXT_MUTED : Theme.TEXT);
        g.draw(new Line2D.Double(cx, cy, cx + Math.cos(a) * len, cy - Math.sin(a) * len));
        g.setColor(cur);
        g.fill(new Ellipse2D.Double(cx - 8, cy - 8, 16, 16));
        g.setColor(Theme.CARD);
        g.fill(new Ellipse2D.Double(cx - 3.5, cy - 3.5, 7, 7));

        // valor
        String value = empty ? "--" : String.valueOf((int) Math.round(shown));
        g.setFont(Theme.font(Font.BOLD, 40f));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(empty ? Theme.TEXT_MUTED : Theme.TEXT);
        int vy = cy - d / 6;
        g.drawString(value, cx - fm.stringWidth(value) / 2, vy);
        g.setFont(Theme.font(11.5f));
        fm = g.getFontMetrics();
        String sub = empty ? "sin evaluar" : "RIESGO " + RiskLevel.fromScore((int) Math.round(shown)).getLabel().toUpperCase();
        g.setColor(empty ? Theme.TEXT_MUTED : cur);
        g.drawString(sub, cx - fm.stringWidth(sub) / 2, vy + 20);

        g.setColor(Theme.TEXT_MUTED);
        g.setFont(Theme.font(11f));
        g.drawString("0", (int) x + stroke / 2 - 3, cy + 22);
        g.drawString("100", (int) (x + d) - stroke / 2 - 10, cy + 22);
        g.dispose();
    }

    private void drawZone(Graphics2D g, double x, double y, double d, int from, int to, Color c) {
        g.setColor(Theme.alpha(c, 150));
        g.draw(new Arc2D.Double(x, y, d, d, 180 - from * 1.8 - 0.8, -(to - from) * 1.8 + 1.6, Arc2D.OPEN));
    }
}
