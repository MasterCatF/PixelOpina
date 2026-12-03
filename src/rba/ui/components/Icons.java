package rba.ui.components;

import rba.ui.Theme;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Iconos vectoriales dibujados con Java2D (no requieren archivos de imagen). */
public final class Icons implements Icon {

    public enum Type {
        SHIELD, DASHBOARD, KEY, BOLT, USERS, USER, CLOCK, LIST, FLASK, GEAR, CHECK, CROSS, WARNING, LOCK,
        UNLOCK, GLOBE, DEVICE, REFRESH, TRASH, PLUS, EYE, EYE_OFF, FOLDER, DOWNLOAD, PLAY, STOP, PHONE, HASH, SEARCH, LOGOUT
    }

    private final Type type;
    private final int size;
    private final Color color;

    public Icons(Type type, int size, Color color) {
        this.type = type;
        this.size = size;
        this.color = color;
    }

    public static Icons of(Type t, int size, Color c) { return new Icons(t, size, c); }
    public static Icons of(Type t, Color c) { return new Icons(t, 16, c); }
    public static Icons of(Type t) { return new Icons(t, 16, Theme.TEXT); }

    @Override public int getIconWidth() { return size; }
    @Override public int getIconHeight() { return size; }

    @Override
    public void paintIcon(Component c, Graphics g0, int x, int y) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hints(g);
        g.translate(x, y);
        double s = size / 24.0;
        g.scale(s, s);
        g.setColor(color);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        draw(g);
        g.dispose();
    }

    private void draw(Graphics2D g) {
        switch (type) {
            case SHIELD -> {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 2.5); p.lineTo(20, 5.5); p.lineTo(20, 11.5);
                p.curveTo(20, 16.5, 16.5, 20, 12, 21.5);
                p.curveTo(7.5, 20, 4, 16.5, 4, 11.5);
                p.lineTo(4, 5.5); p.closePath();
                g.draw(p);
                Path2D ck = new Path2D.Double();
                ck.moveTo(8.5, 12); ck.lineTo(11, 14.5); ck.lineTo(15.5, 9.5);
                g.draw(ck);
            }
            case DASHBOARD -> {
                g.draw(new RoundRectangle2D.Double(3, 3, 7, 9, 2, 2));
                g.draw(new RoundRectangle2D.Double(14, 3, 7, 5, 2, 2));
                g.draw(new RoundRectangle2D.Double(14, 12, 7, 9, 2, 2));
                g.draw(new RoundRectangle2D.Double(3, 16, 7, 5, 2, 2));
            }
            case KEY -> {
                g.draw(new Ellipse2D.Double(3, 9, 8, 8));
                g.draw(new Line2D.Double(11, 13, 21, 13));
                g.draw(new Line2D.Double(18, 13, 18, 17));
                g.draw(new Line2D.Double(21, 13, 21, 16));
            }
            case BOLT -> {
                Path2D p = new Path2D.Double();
                p.moveTo(13, 2); p.lineTo(4, 14); p.lineTo(12, 14); p.lineTo(11, 22); p.lineTo(20, 10);
                p.lineTo(12, 10); p.closePath();
                g.draw(p);
            }
            case USERS -> {
                g.draw(new Ellipse2D.Double(5, 4, 7, 7));
                g.draw(new Arc2D.Double(2, 13, 13, 12, 0, 180, Arc2D.OPEN));
                g.draw(new Arc2D.Double(13, 4, 7, 7, -60, 240, Arc2D.OPEN));
                g.draw(new Arc2D.Double(15, 13, 8, 12, 0, 120, Arc2D.OPEN));
            }
            case USER -> {
                g.draw(new Ellipse2D.Double(8, 3, 8, 8));
                g.draw(new Arc2D.Double(4, 13, 16, 14, 0, 180, Arc2D.OPEN));
            }
            case CLOCK -> {
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g.draw(new Line2D.Double(12, 7, 12, 12));
                g.draw(new Line2D.Double(12, 12, 15.5, 14));
            }
            case LIST -> {
                g.draw(new RoundRectangle2D.Double(4, 2.5, 16, 19, 3, 3));
                g.draw(new Line2D.Double(8, 8, 16, 8));
                g.draw(new Line2D.Double(8, 12, 16, 12));
                g.draw(new Line2D.Double(8, 16, 13, 16));
            }
            case FLASK -> {
                Path2D p = new Path2D.Double();
                p.moveTo(9, 3); p.lineTo(9, 9); p.lineTo(4, 19); p.quadTo(3.5, 21, 6, 21);
                p.lineTo(18, 21); p.quadTo(20.5, 21, 20, 19); p.lineTo(15, 9); p.lineTo(15, 3);
                g.draw(p);
                g.draw(new Line2D.Double(7.5, 3, 16.5, 3));
                g.draw(new Line2D.Double(7, 15, 17, 15));
            }
            case GEAR -> {
                g.draw(new Ellipse2D.Double(8.5, 8.5, 7, 7));
                for (int i = 0; i < 8; i++) {
                    double a = Math.toRadians(i * 45);
                    g.draw(new Line2D.Double(12 + Math.cos(a) * 6.5, 12 + Math.sin(a) * 6.5,
                            12 + Math.cos(a) * 9.5, 12 + Math.sin(a) * 9.5));
                }
                g.draw(new Ellipse2D.Double(5.5, 5.5, 13, 13));
            }
            case CHECK -> {
                Path2D p = new Path2D.Double();
                p.moveTo(5, 12.5); p.lineTo(10, 17.5); p.lineTo(19.5, 7);
                g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(p);
            }
            case CROSS -> {
                g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(6, 6, 18, 18));
                g.draw(new Line2D.Double(18, 6, 6, 18));
            }
            case WARNING -> {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 3); p.lineTo(22, 20.5); p.lineTo(2, 20.5); p.closePath();
                g.draw(p);
                g.draw(new Line2D.Double(12, 9.5, 12, 14));
                g.fill(new Ellipse2D.Double(10.8, 16.3, 2.4, 2.4));
            }
            case LOCK, UNLOCK -> {
                g.draw(new RoundRectangle2D.Double(4, 10.5, 16, 11, 3, 3));
                if (type == Type.LOCK) g.draw(new Arc2D.Double(7.5, 3, 9, 14, 0, 180, Arc2D.OPEN));
                else g.draw(new Arc2D.Double(7.5, 2, 9, 14, 20, 160, Arc2D.OPEN));
                if (type == Type.LOCK) {
                    g.draw(new Line2D.Double(7.5, 10, 7.5, 10.5));
                    g.draw(new Line2D.Double(16.5, 10, 16.5, 10.5));
                }
                g.fill(new Ellipse2D.Double(10.5, 14.5, 3, 3));
            }
            case GLOBE -> {
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g.draw(new Ellipse2D.Double(8, 3, 8, 18));
                g.draw(new Line2D.Double(3.5, 12, 20.5, 12));
            }
            case DEVICE -> {
                g.draw(new RoundRectangle2D.Double(3, 4, 18, 12, 3, 3));
                g.draw(new Line2D.Double(8, 20, 16, 20));
                g.draw(new Line2D.Double(12, 16, 12, 20));
            }
            case PHONE -> {
                g.draw(new RoundRectangle2D.Double(6.5, 2.5, 11, 19, 3, 3));
                g.draw(new Line2D.Double(10.5, 18, 13.5, 18));
            }
            case REFRESH -> {
                g.draw(new Arc2D.Double(4, 4, 16, 16, 40, 280, Arc2D.OPEN));
                Path2D p = new Path2D.Double();
                p.moveTo(19.5, 3.5); p.lineTo(19.5, 8.5); p.lineTo(14.5, 8.5);
                g.draw(p);
            }
            case TRASH -> {
                g.draw(new Line2D.Double(4, 6.5, 20, 6.5));
                g.draw(new RoundRectangle2D.Double(6, 6.5, 12, 15, 2, 2));
                g.draw(new Line2D.Double(9.5, 3, 14.5, 3));
                g.draw(new Line2D.Double(10, 10.5, 10, 17));
                g.draw(new Line2D.Double(14, 10.5, 14, 17));
            }
            case PLUS -> {
                g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(12, 5, 12, 19));
                g.draw(new Line2D.Double(5, 12, 19, 12));
            }
            case EYE, EYE_OFF -> {
                Path2D p = new Path2D.Double();
                p.moveTo(2, 12); p.quadTo(12, 1, 22, 12); p.quadTo(12, 23, 2, 12);
                g.draw(p);
                g.draw(new Ellipse2D.Double(9, 9, 6, 6));
                if (type == Type.EYE_OFF) g.draw(new Line2D.Double(4, 20, 20, 4));
            }
            case FOLDER -> {
                Path2D p = new Path2D.Double();
                p.moveTo(3, 6); p.lineTo(9, 6); p.lineTo(11, 8.5); p.lineTo(21, 8.5); p.lineTo(21, 19);
                p.lineTo(3, 19); p.closePath();
                g.draw(p);
            }
            case DOWNLOAD -> {
                g.draw(new Line2D.Double(12, 3, 12, 15));
                Path2D p = new Path2D.Double();
                p.moveTo(7, 10.5); p.lineTo(12, 15.5); p.lineTo(17, 10.5);
                g.draw(p);
                g.draw(new Line2D.Double(4, 20, 20, 20));
            }
            case PLAY -> {
                Path2D p = new Path2D.Double();
                p.moveTo(7, 4); p.lineTo(19, 12); p.lineTo(7, 20); p.closePath();
                g.fill(p);
            }
            case STOP -> g.fill(new RoundRectangle2D.Double(6, 6, 12, 12, 3, 3));
            case HASH -> {
                g.draw(new Line2D.Double(9, 3, 7, 21));
                g.draw(new Line2D.Double(17, 3, 15, 21));
                g.draw(new Line2D.Double(4, 9, 20.5, 9));
                g.draw(new Line2D.Double(3.5, 15, 20, 15));
            }
            case SEARCH -> {
                g.draw(new Ellipse2D.Double(3.5, 3.5, 13, 13));
                g.draw(new Line2D.Double(15, 15, 20.5, 20.5));
            }
            case LOGOUT -> {
                Path2D p = new Path2D.Double();
                p.moveTo(10, 4); p.lineTo(4, 4); p.lineTo(4, 20); p.lineTo(10, 20);
                g.draw(p);
                g.draw(new Line2D.Double(9, 12, 20, 12));
                Path2D a = new Path2D.Double();
                a.moveTo(16, 8); a.lineTo(20, 12); a.lineTo(16, 16);
                g.draw(a);
            }
        }
    }
}
