package rba.ui.components;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;

/**
 * Distribuye los hijos en columnas de alto completo.
 * Cada especificación &gt; 1 es un ancho fijo en píxeles; un valor entre 0 y 1 es un peso
 * para repartir el espacio restante. A diferencia de GridBagLayout, nunca "colapsa" a
 * tamaños mínimos cuando el contenido es más ancho que la ventana.
 */
public class ColumnsLayout implements LayoutManager {

    private final int gap;
    private final double[] specs;

    public ColumnsLayout(int gap, double... specs) {
        this.gap = gap;
        this.specs = specs;
    }

    private double spec(int i) { return i < specs.length ? specs[i] : 1.0; }

    @Override
    public void layoutContainer(Container parent) {
        Insets in = parent.getInsets();
        int n = parent.getComponentCount();
        int w = parent.getWidth() - in.left - in.right - gap * Math.max(0, n - 1);
        int h = parent.getHeight() - in.top - in.bottom;
        int fixed = 0;
        double weights = 0;
        for (int i = 0; i < n; i++) {
            if (spec(i) > 1) fixed += (int) spec(i);
            else weights += spec(i);
        }
        int flex = Math.max(0, w - fixed);
        int x = in.left;
        for (int i = 0; i < n; i++) {
            Component c = parent.getComponent(i);
            int cw = spec(i) > 1 ? (int) spec(i) : (int) Math.round(flex * spec(i) / Math.max(weights, 1e-9));
            if (i == n - 1) cw = parent.getWidth() - in.right - x;
            c.setBounds(x, in.top, Math.max(0, cw), h);
            x += cw + gap;
        }
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
        Insets in = parent.getInsets();
        int h = 0, w = 0;
        for (int i = 0; i < parent.getComponentCount(); i++) {
            Component c = parent.getComponent(i);
            h = Math.max(h, c.getPreferredSize().height);
            w += spec(i) > 1 ? (int) spec(i) : 260;
        }
        w += gap * Math.max(0, parent.getComponentCount() - 1);
        return new Dimension(w + in.left + in.right, h + in.top + in.bottom);
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) { return preferredLayoutSize(parent); }

    @Override public void addLayoutComponent(String name, Component comp) { }
    @Override public void removeLayoutComponent(Component comp) { }
}
