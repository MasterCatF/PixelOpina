package rba.ui;

import rba.ui.components.Logo;
import rba.ui.components.RoundedPanel;
import rba.ui.components.UI;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JWindow;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

/** Pantalla de carga mostrada mientras se inicializa el sistema. */
public class SplashWindow extends JWindow {

    private final JLabel status = UI.label("Iniciando…", 12f, false, Theme.TEXT_DIM);
    private final Bar bar = new Bar();

    public SplashWindow() {
        setBackground(new Color(0, 0, 0, 0));
        RoundedPanel root = new RoundedPanel(new BorderLayout(0, 18));
        root.setBackground(Theme.SURFACE);
        root.border(Theme.BORDER_LIGHT).accent(Theme.CYAN).glow(false).radius(24);
        root.setBorder(UI.pad(34, 40, 28, 40));

        JPanel top = UI.transparent(new FlowLayout(FlowLayout.LEFT, 16, 0));
        top.add(new Logo(64));
        JPanel t = UI.vbox();
        t.add(UI.label("SENTINEL RBA", 28f, true, Theme.TEXT));
        t.add(UI.label("Simulador de Autenticación Basada en Riesgo", 13.5f, false, Theme.CYAN));
        top.add(t);
        root.add(top, BorderLayout.NORTH);

        JPanel mid = UI.vbox();
        mid.add(UI.label("SHA-256 + salt · análisis de comportamiento · MFA adaptativo · auditoría", 12f, false, Theme.TEXT_MUTED));
        root.add(mid, BorderLayout.CENTER);

        JPanel bottom = UI.transparent(new BorderLayout(0, 8));
        bottom.add(bar, BorderLayout.NORTH);
        bottom.add(status, BorderLayout.SOUTH);
        root.add(bottom, BorderLayout.SOUTH);

        setContentPane(root);
        setSize(560, 250);
        setShape(new RoundRectangle2D.Double(0, 0, 560, 250, 24, 24));
        setLocationRelativeTo(null);
    }

    public void progress(double fraction, String text) {
        bar.fraction = fraction;
        status.setText(text);
        bar.repaint();
    }

    private static class Bar extends JComponent {
        double fraction;

        Bar() { setPreferredSize(new Dimension(400, 6)); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.hints(g);
            g.setColor(Theme.INPUT);
            g.fill(new RoundRectangle2D.Double(0, 0, getWidth(), 6, 6, 6));
            g.setPaint(new GradientPaint(0, 0, Theme.CYAN, getWidth(), 0, Theme.ACCENT));
            g.fill(new RoundRectangle2D.Double(0, 0, getWidth() * fraction, 6, 6, 6));
            g.dispose();
        }
    }
}
