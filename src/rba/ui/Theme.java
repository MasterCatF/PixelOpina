package rba.ui;

import rba.model.AuthStatus;
import rba.model.Decision;
import rba.model.LogLevel;
import rba.model.RiskLevel;

import javax.swing.BorderFactory;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.metal.MetalLookAndFeel;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.util.Arrays;
import java.util.List;

/** Paleta, tipografías y utilidades visuales del tema oscuro "Sentinel". */
public final class Theme {

    public static final Color BG = new Color(0x0A101D);
    public static final Color SIDEBAR = new Color(0x070C17);
    public static final Color SURFACE = new Color(0x0F1729);
    public static final Color CARD = new Color(0x131D31);
    public static final Color CARD_HOVER = new Color(0x1A2640);
    public static final Color INPUT = new Color(0x0C1424);
    public static final Color BORDER = new Color(0x22304A);
    public static final Color BORDER_LIGHT = new Color(0x31446A);

    public static final Color TEXT = new Color(0xE6EBF5);
    public static final Color TEXT_DIM = new Color(0x9AA8C0);
    public static final Color TEXT_MUTED = new Color(0x62718C);

    public static final Color ACCENT = new Color(0x3B82F6);
    public static final Color ACCENT_DARK = new Color(0x1D4ED8);
    public static final Color CYAN = new Color(0x22D3EE);
    public static final Color PURPLE = new Color(0xA78BFA);
    public static final Color SUCCESS = new Color(0x22C55E);
    public static final Color WARNING = new Color(0xF59E0B);
    public static final Color DANGER = new Color(0xEF4444);
    public static final Color CRITICAL = new Color(0xE11D48);

    public static final String FONT_FAMILY = pickFont("Segoe UI", "Inter", "Helvetica Neue", "SansSerif");
    public static final String MONO_FAMILY = pickFont("Cascadia Mono", "JetBrains Mono", "Consolas", "Monospaced");

    private Theme() { }

    private static String pickFont(String... names) {
        List<String> available = Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String n : names) if (available.contains(n)) return n;
        return names[names.length - 1];
    }

    public static Font font(int style, float size) { return new Font(FONT_FAMILY, style, Math.round(size)).deriveFont(size); }
    public static Font font(float size) { return font(Font.PLAIN, size); }
    public static Font bold(float size) { return font(Font.BOLD, size); }
    public static Font mono(float size) { return new Font(MONO_FAMILY, Font.PLAIN, Math.round(size)).deriveFont(size); }

    public static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }

    public static Color mix(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    public static Color riskColor(RiskLevel l) {
        return switch (l) {
            case LOW -> SUCCESS;
            case MEDIUM -> WARNING;
            case HIGH -> DANGER;
            case CRITICAL -> CRITICAL;
        };
    }

    public static Color scoreColor(int score) { return riskColor(RiskLevel.fromScore(score)); }

    public static Color logColor(LogLevel l) {
        return switch (l) {
            case INFO -> ACCENT;
            case WARN -> WARNING;
            case ALERT -> DANGER;
            case CRITICAL -> CRITICAL;
        };
    }

    public static Color decisionColor(Decision d) {
        return switch (d) {
            case ALLOW -> SUCCESS;
            case CHALLENGE -> WARNING;
            case DENY -> DANGER;
        };
    }

    public static Color statusColor(AuthStatus s) {
        return switch (s) {
            case SUCCESS -> SUCCESS;
            case MFA_REQUIRED -> WARNING;
            case INVALID_CREDENTIALS, MFA_FAILED, MFA_EXPIRED -> DANGER;
            case ACCOUNT_LOCKED, BLOCKED_BY_RISK -> CRITICAL;
        };
    }

    public static void hints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    /** Instala el Look & Feel Metal con el tema oscuro y ajustes globales. */
    public static void install() {
        System.setProperty("awt.useSystemAAFontSettings", "lcd");
        System.setProperty("swing.aatext", "true");
        try {
            MetalLookAndFeel.setCurrentTheme(new DarkMetalTheme());
            UIManager.setLookAndFeel(new MetalLookAndFeel());
        } catch (Exception e) {
            System.err.println("No se pudo aplicar el tema: " + e.getMessage());
        }
        FontUIResource base = new FontUIResource(font(13f));
        for (Object key : UIManager.getLookAndFeelDefaults().keySet().toArray()) {
            if (key.toString().endsWith(".font")) UIManager.put(key, base);
        }
        put("Panel.background", BG);
        put("OptionPane.background", CARD);
        put("OptionPane.messageForeground", TEXT);
        put("Label.foreground", TEXT);
        put("ToolTip.background", new Color(0x1E2A44));
        put("ToolTip.foreground", TEXT);
        UIManager.put("ToolTip.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_LIGHT), BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        put("Table.background", CARD);
        put("Table.foreground", TEXT);
        put("Table.gridColor", BORDER);
        put("Table.selectionBackground", alpha(ACCENT, 90));
        put("Table.selectionForeground", TEXT);
        put("TableHeader.background", SURFACE);
        put("TableHeader.foreground", TEXT_DIM);
        put("ScrollPane.background", CARD);
        put("Viewport.background", CARD);
        put("TextField.background", INPUT);
        put("TextField.foreground", TEXT);
        put("TextField.caretForeground", CYAN);
        put("PasswordField.background", INPUT);
        put("PasswordField.foreground", TEXT);
        put("PasswordField.caretForeground", CYAN);
        put("TextArea.background", INPUT);
        put("TextArea.foreground", TEXT);
        put("TextPane.background", INPUT);
        put("ComboBox.background", INPUT);
        put("ComboBox.foreground", TEXT);
        put("ComboBox.selectionBackground", ACCENT_DARK);
        put("ComboBox.selectionForeground", Color.WHITE);
        put("List.background", INPUT);
        put("List.foreground", TEXT);
        put("List.selectionBackground", ACCENT_DARK);
        put("List.selectionForeground", Color.WHITE);
        put("CheckBox.foreground", TEXT);
        put("RadioButton.foreground", TEXT);
        put("Spinner.background", INPUT);
        put("FormattedTextField.background", INPUT);
        put("FormattedTextField.foreground", TEXT);
        put("FormattedTextField.caretForeground", CYAN);
        put("ProgressBar.foreground", ACCENT);
        put("ProgressBar.background", INPUT);
        put("PopupMenu.background", CARD);
        put("MenuItem.background", CARD);
        put("MenuItem.foreground", TEXT);
        put("MenuItem.selectionBackground", ACCENT_DARK);
        put("MenuItem.selectionForeground", Color.WHITE);
        put("SplitPane.background", BG);
        put("SplitPaneDivider.draggingColor", BORDER_LIGHT);
        put("Slider.background", CARD);
        put("Slider.foreground", ACCENT);
        put("Button.background", CARD_HOVER);
        put("Button.foreground", TEXT);
        UIManager.put("PopupMenu.border", BorderFactory.createLineBorder(BORDER_LIGHT));
        UIManager.put("SplitPane.border", BorderFactory.createEmptyBorder());
        UIManager.put("SplitPaneDivider.border", BorderFactory.createEmptyBorder());
        UIManager.put("Table.focusCellHighlightBorder", BorderFactory.createEmptyBorder());
        UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder());
    }

    private static void put(String key, Color c) {
        UIManager.put(key, new ColorUIResource(c));
    }
}
