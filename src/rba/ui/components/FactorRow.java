package rba.ui.components;

import rba.model.RiskFactor;
import rba.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

/** Fila visual para un factor de riesgo: barra de severidad, título, detalle y puntos. */
public class FactorRow extends JPanel {

    private final Color color;

    public FactorRow(RiskFactor f) {
        super(new BorderLayout(12, 0));
        setOpaque(false);
        color = f.isMitigating() ? Theme.SUCCESS : Theme.riskColor(f.severity());
        setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 12));

        JPanel texts = UI.vbox();
        JPanel titleRow = UI.transparent(new BorderLayout(8, 0));
        JLabel title = UI.label(f.title(), 13f, true, Theme.TEXT);
        JLabel id = UI.label(f.ruleId(), 10.5f, false, Theme.TEXT_MUTED);
        id.setFont(Theme.mono(10.5f));
        titleRow.add(title, BorderLayout.WEST);
        titleRow.add(id, BorderLayout.CENTER);
        titleRow.setAlignmentX(0f);
        texts.add(titleRow);
        JLabel detail = UI.label(f.detail(), 12f, false, Theme.TEXT_DIM);
        detail.setBorder(BorderFactory.createEmptyBorder(3, 0, 0, 0));
        detail.setAlignmentX(0f);
        texts.add(detail);

        Badge pts = new Badge((f.points() > 0 ? "+" : "") + f.points(), color);
        pts.setFont(Theme.bold(13f));
        JPanel right = UI.transparent(new BorderLayout());
        right.add(pts, BorderLayout.CENTER);
        right.setPreferredSize(new Dimension(58, 28));

        add(texts, BorderLayout.CENTER);
        add(right, BorderLayout.EAST);
        setAlignmentX(0f);
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hints(g);
        int w = getWidth(), h = getHeight();
        g.setColor(Theme.alpha(color, 18));
        g.fill(new RoundRectangle2D.Double(0, 2, w - 1, h - 5, 12, 12));
        g.setColor(Theme.alpha(color, 70));
        g.draw(new RoundRectangle2D.Double(0, 2, w - 1, h - 5, 12, 12));
        g.setColor(color);
        g.fill(new RoundRectangle2D.Double(4, 8, 4, h - 17, 4, 4));
        g.dispose();
    }
}
