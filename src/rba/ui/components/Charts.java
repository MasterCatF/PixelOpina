package rba.ui.components;

import rba.ui.Theme;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Gráficos ligeros dibujados con Java2D. */
public final class Charts {

    private Charts() { }

    // ======================================================================= barras

    /** Gráfico de barras verticales con etiquetas. */
    public static class BarChart extends JComponent {
        public record Bar(String label, int value, Color color) { }

        private List<Bar> bars = new ArrayList<>();

        public BarChart() {
            setPreferredSize(new Dimension(320, 220));
        }

        public void setBars(List<Bar> bars) {
            this.bars = bars;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.hints(g);
            int w = getWidth(), h = getHeight();
            int top = 22, bottom = 34, left = 8;
            int chartH = h - top - bottom;
            int max = 1;
            for (Bar b : bars) max = Math.max(max, b.value());
            int total = 0;
            for (Bar b : bars) total += b.value();

            g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[]{3, 4}, 0));
            g.setColor(Theme.BORDER);
            for (int i = 0; i <= 4; i++) {
                int y = top + chartH * i / 4;
                g.draw(new Line2D.Double(left, y, w - left, y));
            }
            if (bars.isEmpty()) { g.dispose(); return; }
            int slot = (w - 2 * left) / bars.size();
            int bw = Math.min(56, (int) (slot * 0.55));
            for (int i = 0; i < bars.size(); i++) {
                Bar b = bars.get(i);
                int bh = (int) ((double) b.value() / max * (chartH - 6));
                int x = left + slot * i + (slot - bw) / 2;
                int y = top + chartH - bh;
                g.setPaint(new GradientPaint(0, y, b.color(), 0, top + chartH, Theme.alpha(b.color(), 70)));
                g.fill(new RoundRectangle2D.Double(x, y, bw, Math.max(bh, 2), 10, 10));
                g.setFont(Theme.bold(13f));
                FontMetrics fm = g.getFontMetrics();
                String v = String.valueOf(b.value());
                g.setColor(Theme.TEXT);
                g.drawString(v, x + (bw - fm.stringWidth(v)) / 2, y - 6);
                g.setFont(Theme.font(11.5f));
                fm = g.getFontMetrics();
                g.setColor(Theme.TEXT_DIM);
                g.drawString(b.label(), left + slot * i + (slot - fm.stringWidth(b.label())) / 2, h - bottom + 18);
                if (total > 0) {
                    String pct = Math.round(100.0 * b.value() / total) + "%";
                    g.setColor(Theme.TEXT_MUTED);
                    g.setFont(Theme.font(10.5f));
                    fm = g.getFontMetrics();
                    g.drawString(pct, left + slot * i + (slot - fm.stringWidth(pct)) / 2, h - bottom + 31);
                }
            }
            g.dispose();
        }
    }

    // ======================================================================= línea

    /** Serie temporal de puntajes con líneas de umbral. */
    public static class ScoreLineChart extends JComponent {
        private List<Integer> values = new ArrayList<>();
        private int mfa = 30, block = 75;

        public ScoreLineChart() {
            setPreferredSize(new Dimension(520, 220));
        }

        public void setData(List<Integer> values, int mfa, int block) {
            this.values = values;
            this.mfa = mfa;
            this.block = block;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.hints(g);
            int w = getWidth(), h = getHeight();
            int left = 34, right = 12, top = 14, bottom = 24;
            int cw = w - left - right, ch = h - top - bottom;

            g.setFont(Theme.font(10.5f));
            for (int v = 0; v <= 100; v += 25) {
                int y = top + ch - ch * v / 100;
                g.setColor(Theme.alpha(Theme.BORDER, 200));
                g.setStroke(new BasicStroke(1f));
                g.draw(new Line2D.Double(left, y, w - right, y));
                g.setColor(Theme.TEXT_MUTED);
                g.drawString(String.valueOf(v), 4, y + 4);
            }
            threshold(g, left, top, cw, ch, mfa, Theme.WARNING, "MFA " + mfa);
            threshold(g, left, top, cw, ch, block, Theme.DANGER, "Bloqueo " + block);

            if (values.isEmpty()) {
                g.setColor(Theme.TEXT_MUTED);
                g.setFont(Theme.font(13f));
                String s = "Aún no hay intentos registrados";
                g.drawString(s, left + (cw - g.getFontMetrics().stringWidth(s)) / 2, top + ch / 2);
                g.dispose();
                return;
            }
            int n = values.size();
            double step = n > 1 ? (double) cw / (n - 1) : 0;
            Path2D line = new Path2D.Double();
            Path2D area = new Path2D.Double();
            for (int i = 0; i < n; i++) {
                double x = left + (n > 1 ? i * step : cw / 2.0);
                double y = top + ch - ch * values.get(i) / 100.0;
                if (i == 0) { line.moveTo(x, y); area.moveTo(x, top + ch); area.lineTo(x, y); }
                else { line.lineTo(x, y); area.lineTo(x, y); }
                if (i == n - 1) { area.lineTo(x, top + ch); area.closePath(); }
            }
            g.setPaint(new GradientPaint(0, top, Theme.alpha(Theme.ACCENT, 90), 0, top + ch, Theme.alpha(Theme.ACCENT, 0)));
            g.fill(area);
            g.setColor(Theme.ACCENT);
            g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(line);
            for (int i = 0; i < n; i++) {
                double x = left + (n > 1 ? i * step : cw / 2.0);
                double y = top + ch - ch * values.get(i) / 100.0;
                Color c = Theme.scoreColor(values.get(i));
                g.setColor(Theme.CARD);
                g.fill(new Ellipse2D.Double(x - 5, y - 5, 10, 10));
                g.setColor(c);
                g.fill(new Ellipse2D.Double(x - 3.5, y - 3.5, 7, 7));
            }
            g.setColor(Theme.TEXT_MUTED);
            g.setFont(Theme.font(10.5f));
            g.drawString("← intentos más antiguos", left, h - 6);
            String r = "más recientes →";
            g.drawString(r, w - right - g.getFontMetrics().stringWidth(r), h - 6);
            g.dispose();
        }

        private void threshold(Graphics2D g, int left, int top, int cw, int ch, int v, Color c, String label) {
            int y = top + ch - ch * v / 100;
            g.setColor(Theme.alpha(c, 170));
            g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[]{6, 5}, 0));
            g.draw(new Line2D.Double(left, y, left + cw, y));
            g.setFont(Theme.bold(10f));
            int sw = g.getFontMetrics().stringWidth(label);
            g.drawString(label, left + cw - sw - 4, y - 4);
        }
    }

    // ======================================================================= histograma horario

    /** Histograma de 24 barras con la distribución horaria de accesos. */
    public static class HourHistogram extends JComponent {
        private int[] hours = new int[24];
        private int highlight = -1;

        public HourHistogram() {
            setPreferredSize(new Dimension(300, 110));
        }

        public void setData(int[] hours, int highlight) {
            this.hours = hours == null ? new int[24] : hours;
            this.highlight = highlight;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.hints(g);
            int w = getWidth(), h = getHeight();
            int bottom = 18;
            int ch = h - bottom - 6;
            int max = 1;
            for (int v : hours) max = Math.max(max, v);
            double slot = (double) w / 24;
            for (int i = 0; i < 24; i++) {
                int bh = hours[i] == 0 ? 2 : (int) Math.max(4, (double) hours[i] / max * ch);
                double x = i * slot + 1.5;
                Color c = (i <= 5) ? Theme.PURPLE : Theme.CYAN;
                if (i == highlight) c = Theme.WARNING;
                g.setColor(hours[i] == 0 ? Theme.BORDER : Theme.alpha(c, 200));
                g.fill(new RoundRectangle2D.Double(x, 6 + ch - bh, slot - 3, bh, 4, 4));
                if (i % 3 == 0) {
                    g.setColor(Theme.TEXT_MUTED);
                    g.setFont(Theme.font(9.5f));
                    g.drawString(String.format("%02d", i), (int) x, h - 4);
                }
            }
            g.dispose();
        }
    }

    // ======================================================================= barra de fortaleza

    /** Barra segmentada para la fortaleza de contraseñas (0-4). */
    public static class StrengthBar extends JComponent {
        private int score = -1;

        public StrengthBar() {
            setPreferredSize(new Dimension(200, 8));
        }

        public void setScore(int s) { score = s; repaint(); }

        public static Color colorFor(int s) {
            return switch (s) {
                case 0 -> Theme.CRITICAL;
                case 1 -> Theme.DANGER;
                case 2 -> Theme.WARNING;
                case 3 -> new Color(0x84CC16);
                default -> Theme.SUCCESS;
            };
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.hints(g);
            int gap = 6;
            double sw = (getWidth() - gap * 4) / 5.0;
            for (int i = 0; i < 5; i++) {
                g.setColor(score >= 0 && i <= score ? colorFor(score) : Theme.BORDER);
                g.fill(new RoundRectangle2D.Double(i * (sw + gap), 0, sw, getHeight(), getHeight(), getHeight()));
            }
            g.dispose();
        }
    }

    // ======================================================================= zonas de decisión

    /** Barra con las tres zonas de decisión (permitir / MFA / bloquear). */
    public static class ThresholdBar extends JComponent {
        private int mfa = 30, block = 75;

        public ThresholdBar() {
            setPreferredSize(new Dimension(400, 54));
        }

        public void setThresholds(int mfa, int block) {
            this.mfa = mfa;
            this.block = block;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.hints(g);
            int w = getWidth();
            int barH = 16;
            int xm = w * mfa / 100, xb = w * block / 100;
            g.setColor(Theme.SUCCESS);
            g.fill(new RoundRectangle2D.Double(0, 0, Math.max(xm, 1), barH, 8, 8));
            g.setColor(Theme.WARNING);
            g.fillRect(xm, 0, Math.max(0, xb - xm), barH);
            g.setColor(Theme.DANGER);
            g.fill(new RoundRectangle2D.Double(xb, 0, Math.max(0, w - xb), barH, 8, 8));
            g.setFont(Theme.bold(11f));
            g.setColor(Theme.TEXT);
            label(g, "PERMITIR", 0, xm, barH + 18);
            label(g, "MFA", xm, xb, barH + 18);
            label(g, "BLOQUEAR", xb, w, barH + 18);
            g.setFont(Theme.font(10.5f));
            g.setColor(Theme.TEXT_MUTED);
            label(g, "0–" + (mfa - 1), 0, xm, barH + 34);
            label(g, mfa + "–" + (block - 1), xm, xb, barH + 34);
            label(g, block + "–100", xb, w, barH + 34);
            g.dispose();
        }

        private void label(Graphics2D g, String s, int from, int to, int y) {
            int sw = g.getFontMetrics().stringWidth(s);
            if (to - from < sw) return;
            g.drawString(s, from + (to - from - sw) / 2, y);
        }
    }
}
