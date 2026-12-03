package rba.ui.components;

import rba.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.awt.Window;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Notificación emergente no bloqueante en la esquina inferior derecha de la ventana. */
public final class Toast {

    private static final List<JWindow> OPEN = new ArrayList<>();

    private Toast() { }

    public static void show(Component owner, String title, String message, Color color, Icons.Type icon, int millis) {
        Window w = owner instanceof Window win ? win : SwingUtilities.getWindowAncestor(owner);
        if (w == null || !w.isShowing()) return;
        JWindow win = new JWindow(w);
        win.setBackground(new Color(0, 0, 0, 0));

        RoundedPanel panel = new RoundedPanel(new BorderLayout(12, 0));
        panel.setBackground(new Color(0x18233A));
        panel.border(Theme.alpha(color, 160)).radius(16);
        panel.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 18));

        JComponent ic = new JComponent() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.hints(g);
                g.setColor(Theme.alpha(color, 50));
                g.fill(new RoundRectangle2D.Double(0, 0, 38, 38, 12, 12));
                Icons.of(icon, 20, color).paintIcon(this, g, 9, 9);
                g.dispose();
            }
        };
        ic.setPreferredSize(new Dimension(38, 38));
        JPanel icWrap = UI.transparent(new BorderLayout());
        icWrap.add(ic, BorderLayout.NORTH);

        JPanel texts = UI.vbox();
        JLabel t = UI.label(title, 13.5f, true, Theme.TEXT);
        texts.add(t);
        JLabel m = UI.label("<html><div style='width:250px'>" + message + "</div></html>", 12.5f, false, Theme.TEXT_DIM);
        m.setBorder(BorderFactory.createEmptyBorder(3, 0, 0, 0));
        texts.add(m);

        panel.add(icWrap, BorderLayout.WEST);
        panel.add(texts, BorderLayout.CENTER);
        win.setContentPane(panel);
        win.pack();
        win.setShape(new RoundRectangle2D.Double(0, 0, win.getWidth(), win.getHeight(), 16, 16));

        synchronized (OPEN) {
            OPEN.removeIf(x -> !x.isDisplayable());
            int offset = 0;
            for (JWindow o : OPEN) offset += o.getHeight() + 10;
            Point p = w.getLocationOnScreen();
            win.setLocation(p.x + w.getWidth() - win.getWidth() - 24, p.y + w.getHeight() - win.getHeight() - 52 - offset);
            OPEN.add(win);
        }
        GraphicsDevice gd = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        boolean fade = gd.isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.TRANSLUCENT);
        if (fade) win.setOpacity(0f);
        win.setVisible(true);
        if (fade) {
            Timer in = new Timer(15, null);
            in.addActionListener(e -> {
                float o = Math.min(1f, win.getOpacity() + 0.1f);
                win.setOpacity(o);
                if (o >= 1f) in.stop();
            });
            in.start();
        }
        Timer close = new Timer(millis, e -> {
            if (fade) {
                Timer out = new Timer(15, null);
                out.addActionListener(ev -> {
                    float o = Math.max(0f, win.getOpacity() - 0.08f);
                    win.setOpacity(o);
                    if (o <= 0f) {
                        out.stop();
                        dispose(win);
                    }
                });
                out.start();
            } else {
                dispose(win);
            }
        });
        close.setRepeats(false);
        close.start();
    }

    private static void dispose(JWindow win) {
        win.dispose();
        synchronized (OPEN) {
            OPEN.remove(win);
        }
    }
}
