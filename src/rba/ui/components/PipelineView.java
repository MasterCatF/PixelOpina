package rba.ui.components;

import rba.ui.Theme;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.Arrays;

/** Visualiza las etapas del flujo de autenticación y su estado. */
public class PipelineView extends JComponent {

    public enum State { IDLE, OK, WARN, FAIL, SKIP }

    private final String[] steps;
    private final State[] states;

    public PipelineView(String... steps) {
        this.steps = steps;
        this.states = new State[steps.length];
        Arrays.fill(states, State.IDLE);
        setPreferredSize(new Dimension(500, 74));
    }

    public void setStates(State... s) {
        for (int i = 0; i < states.length; i++) states[i] = i < s.length ? s[i] : State.IDLE;
        repaint();
    }

    public void reset() {
        Arrays.fill(states, State.IDLE);
        repaint();
    }

    private static Color color(State s) {
        return switch (s) {
            case OK -> Theme.SUCCESS;
            case WARN -> Theme.WARNING;
            case FAIL -> Theme.DANGER;
            case SKIP -> Theme.TEXT_MUTED;
            case IDLE -> Theme.BORDER_LIGHT;
        };
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hints(g);
        int n = steps.length;
        int w = getWidth();
        double slot = (double) w / n;
        int cy = 20, r = 13;
        for (int i = 0; i < n - 1; i++) {
            double x1 = slot * i + slot / 2 + r + 4, x2 = slot * (i + 1) + slot / 2 - r - 4;
            Color c = states[i + 1] == State.IDLE || states[i + 1] == State.SKIP ? Theme.BORDER : color(states[i]);
            g.setColor(Theme.alpha(c, 180));
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                    states[i + 1] == State.IDLE || states[i + 1] == State.SKIP ? new float[]{4, 5} : null, 0));
            g.draw(new Line2D.Double(x1, cy, x2, cy));
        }
        for (int i = 0; i < n; i++) {
            double cx = slot * i + slot / 2;
            Color c = color(states[i]);
            if (states[i] != State.IDLE && states[i] != State.SKIP) {
                g.setColor(Theme.alpha(c, 45));
                g.fill(new Ellipse2D.Double(cx - r - 5, cy - r - 5, 2 * r + 10, 2 * r + 10));
            }
            g.setColor(states[i] == State.IDLE ? Theme.INPUT : Theme.alpha(c, 60));
            g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
            g.setColor(c);
            g.setStroke(new BasicStroke(2f));
            g.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
            Icons.Type t = switch (states[i]) {
                case OK -> Icons.Type.CHECK;
                case WARN -> Icons.Type.WARNING;
                case FAIL -> Icons.Type.CROSS;
                default -> null;
            };
            if (t != null) {
                Icons.of(t, 14, Theme.mix(c, Color.WHITE, 0.3)).paintIcon(this, g, (int) cx - 7, cy - 7);
            } else {
                g.setFont(Theme.bold(11f));
                String num = String.valueOf(i + 1);
                g.setColor(Theme.TEXT_MUTED);
                FontMetrics fm = g.getFontMetrics();
                g.drawString(num, (int) cx - fm.stringWidth(num) / 2, cy + 4);
            }
            g.setFont(Theme.font(11.5f));
            FontMetrics fm = g.getFontMetrics();
            g.setColor(states[i] == State.IDLE || states[i] == State.SKIP ? Theme.TEXT_MUTED : Theme.TEXT_DIM);
            String label = steps[i];
            g.drawString(label, (int) (cx - fm.stringWidth(label) / 2.0), cy + r + 22);
            if (states[i] == State.SKIP) {
                g.setFont(Theme.font(10f));
                fm = g.getFontMetrics();
                g.drawString("omitido", (int) (cx - fm.stringWidth("omitido") / 2.0), cy + r + 36);
            }
        }
        g.dispose();
    }
}
