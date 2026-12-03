package rba.ui.components;

import rba.ui.Theme;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/** Botón plano redondeado con animación de hover. */
public class ModernButton extends JButton {

    public enum Style { PRIMARY, SECONDARY, SUCCESS, DANGER, WARNING, GHOST }

    private Style style;
    private float hover;
    private boolean pressed;
    private final Timer anim;
    private boolean hovering;

    public ModernButton(String text) { this(text, null, Style.PRIMARY); }
    public ModernButton(String text, Style style) { this(text, null, style); }

    public ModernButton(String text, Icons.Type icon, Style style) {
        super(text);
        this.style = style;
        if (icon != null) setIcon(Icons.of(icon, 16, foregroundFor(style)));
        setFont(Theme.bold(13f));
        setForeground(foregroundFor(style));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setIconTextGap(8);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setMargin(new java.awt.Insets(0, 10, 0, 10));
        anim = new Timer(15, e -> {
            float target = hovering ? 1f : 0f;
            hover += (target - hover) * 0.25f;
            if (Math.abs(target - hover) < 0.02f) {
                hover = target;
                ((Timer) e.getSource()).stop();
            }
            repaint();
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hovering = true; anim.start(); }
            @Override public void mouseExited(MouseEvent e) { hovering = false; anim.start(); }
            @Override public void mousePressed(MouseEvent e) { pressed = true; repaint(); }
            @Override public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
        });
    }

    public void setStyle(Style style) {
        this.style = style;
        setForeground(foregroundFor(style));
        repaint();
    }

    public void setIconType(Icons.Type type) {
        setIcon(type == null ? null : Icons.of(type, 16, foregroundFor(style)));
    }

    private static Color foregroundFor(Style s) {
        return switch (s) {
            case SECONDARY, GHOST -> Theme.TEXT;
            case WARNING -> new Color(0x1A1204);
            default -> Color.WHITE;
        };
    }

    private Color base() {
        return switch (style) {
            case PRIMARY -> Theme.ACCENT;
            case SECONDARY -> Theme.CARD_HOVER;
            case SUCCESS -> new Color(0x16A34A);
            case DANGER -> new Color(0xDC2626);
            case WARNING -> Theme.WARNING;
            case GHOST -> Theme.alpha(Theme.CARD_HOVER, 0);
        };
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        FontMetrics fm = getFontMetrics(getFont());
        Icon ic = getIcon();
        int w = fm.stringWidth(getText()) + 36 + (ic != null ? ic.getIconWidth() + getIconTextGap() : 0);
        return new Dimension(Math.max(d.width, w), Math.max(38, d.height));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hints(g);
        int w = getWidth(), h = getHeight();
        Color b = base();
        if (!isEnabled()) b = Theme.alpha(Theme.CARD_HOVER, 160);
        Color top = Theme.mix(b, Color.WHITE, 0.10 + hover * 0.12);
        Color bottom = Theme.mix(b, Color.BLACK, pressed ? 0.25 : 0.05);
        if (style == Style.GHOST) {
            g.setColor(Theme.alpha(Theme.CARD_HOVER, (int) (hover * 255)));
            g.fill(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 12, 12));
            g.setColor(Theme.BORDER_LIGHT);
            g.draw(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 12, 12));
        } else {
            if (hover > 0 && isEnabled() && style != Style.SECONDARY) {
                g.setColor(Theme.alpha(b, (int) (60 * hover)));
                g.fill(new RoundRectangle2D.Double(-2, 0, w + 3, h + 3, 16, 16));
            }
            g.setPaint(new GradientPaint(0, 0, top, 0, h, bottom));
            g.fill(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 12, 12));
            g.setColor(Theme.alpha(Color.WHITE, style == Style.SECONDARY ? 18 : 35));
            g.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 2, h - 2, 12, 12));
            if (style == Style.SECONDARY) {
                g.setColor(Theme.mix(Theme.BORDER_LIGHT, Theme.ACCENT, hover));
                g.draw(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 12, 12));
            }
        }
        g.dispose();
        super.paintComponent(g0);
    }
}
