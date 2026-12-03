package rba.ui;

import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.metal.DefaultMetalTheme;

/** Tema Metal oscuro: hace que los componentes estándar de Swing respeten la paleta. */
public class DarkMetalTheme extends DefaultMetalTheme {

    private static final ColorUIResource P1 = new ColorUIResource(Theme.ACCENT);
    private static final ColorUIResource P2 = new ColorUIResource(Theme.ACCENT_DARK);
    private static final ColorUIResource P3 = new ColorUIResource(0x1E3A66);
    private static final ColorUIResource S1 = new ColorUIResource(Theme.BORDER_LIGHT);
    private static final ColorUIResource S2 = new ColorUIResource(Theme.BORDER);
    private static final ColorUIResource S3 = new ColorUIResource(Theme.CARD);
    private static final ColorUIResource WHITE = new ColorUIResource(Theme.INPUT);
    private static final ColorUIResource BLACK = new ColorUIResource(Theme.TEXT);

    @Override public String getName() { return "Sentinel Dark"; }
    @Override protected ColorUIResource getPrimary1() { return P1; }
    @Override protected ColorUIResource getPrimary2() { return P2; }
    @Override protected ColorUIResource getPrimary3() { return P3; }
    @Override protected ColorUIResource getSecondary1() { return S1; }
    @Override protected ColorUIResource getSecondary2() { return S2; }
    @Override protected ColorUIResource getSecondary3() { return S3; }
    @Override protected ColorUIResource getWhite() { return WHITE; }
    @Override protected ColorUIResource getBlack() { return BLACK; }
    @Override public ColorUIResource getControlTextColor() { return BLACK; }
    @Override public ColorUIResource getMenuForeground() { return BLACK; }
    @Override public ColorUIResource getInactiveControlTextColor() { return new ColorUIResource(Theme.TEXT_MUTED); }
    @Override public ColorUIResource getFocusColor() { return new ColorUIResource(Theme.alpha(Theme.ACCENT, 0)); }

    private final FontUIResource font = new FontUIResource(Theme.font(13f));
    @Override public FontUIResource getControlTextFont() { return font; }
    @Override public FontUIResource getSystemTextFont() { return font; }
    @Override public FontUIResource getUserTextFont() { return font; }
    @Override public FontUIResource getMenuTextFont() { return font; }
    @Override public FontUIResource getWindowTitleFont() { return font; }
    @Override public FontUIResource getSubTextFont() { return font; }
}
