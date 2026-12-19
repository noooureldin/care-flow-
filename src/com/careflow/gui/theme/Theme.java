package com.careflow.gui.theme;

import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import java.awt.Color;
import java.awt.Font;
import java.awt.RenderingHints;
import java.awt.Graphics2D;
import java.util.Enumeration;

/** Colours, fonts and spacing used by every screen, so the look is changed in one place. */
public final class Theme {

    public static final Color SIDEBAR = new Color(0x0E2A47);
    public static final Color SIDEBAR_HOVER = new Color(0x24557F);
    public static final Color SIDEBAR_TEXT = new Color(0xC9D8EA);
    public static final Color BACKGROUND = new Color(0xF4F7FB);
    public static final Color SURFACE = Color.WHITE;
    public static final Color BORDER = new Color(0xDCE6F2);
    public static final Color TEXT = new Color(0x1F2F46);
    public static final Color MUTED = new Color(0x6B7C93);
    public static final Color PRIMARY = new Color(0x2878C8);
    public static final Color PRIMARY_DARK = new Color(0x1F66AD);
    public static final Color PRIMARY_SOFT = new Color(0xDCEBFA);
    public static final Color DANGER = new Color(0xE0525B);
    public static final Color DANGER_SOFT = new Color(0xFBE7E8);
    public static final Color WARNING = new Color(0xD9822B);
    public static final Color WARNING_SOFT = new Color(0xFCEBD6);
    public static final Color SUCCESS = new Color(0x1F9D63);
    public static final Color SUCCESS_SOFT = new Color(0xE3F5EC);
    public static final Color INFO = new Color(0x2878C8);
    public static final Color INFO_SOFT = new Color(0xDCEBFA);
    public static final Color ROW_ALT = new Color(0xF0F4F9);
    public static final Color ACCENT = new Color(0x14A39A);
    public static final Color ACCENT_SOFT = new Color(0xDDF4F1);
    public static final Color ORANGE = new Color(0xF2A244);
    public static final Color PURPLE = new Color(0x7B68C8);
    public static final Color PURPLE_SOFT = new Color(0xECE8F8);
    public static final Color HEADLINE = new Color(0x12395E);
    public static final Color FIELD = new Color(0xF4F7FB);
    public static final Color FIELD_BORDER = new Color(0xD5E0EE);
    public static final Color TAB = new Color(0xE8EEF6);
    public static final Color SELECTION = new Color(0xE6F0FB);

    private static final Font REGULAR = Fonts.load("Inter-Regular.otf", Font.PLAIN);
    private static final Font SEMIBOLD = Fonts.load("Inter-SemiBold.otf", Font.BOLD);
    private static final Font STRONG = Fonts.load("Inter-Bold.otf", Font.BOLD);

    public static final Font BODY = REGULAR.deriveFont(13.5f);
    public static final Font BOLD = SEMIBOLD.deriveFont(13.5f);
    public static final Font SMALL = REGULAR.deriveFont(12.5f);
    public static final Font SMALL_BOLD = SEMIBOLD.deriveFont(11.5f);
    public static final Font TITLE = STRONG.deriveFont(24f);
    public static final Font HEADING = SEMIBOLD.deriveFont(17f);
    public static final Font BIG_NUMBER = STRONG.deriveFont(30f);

    private Theme() {
    }

    public static void install() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // the default look and feel is acceptable
        }
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            if (UIManager.get(key) instanceof FontUIResource) {
                UIManager.put(key, new FontUIResource(BODY));
            }
        }
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("OptionPane.background", SURFACE);
        UIManager.put("ScrollBar.thumb", new Color(0xCBD5E1));
        UIManager.put("ToolTip.font", SMALL);
        UIManager.put("Table.scrollPaneBorder", javax.swing.BorderFactory.createEmptyBorder());
        UIManager.put("ScrollPane.border", javax.swing.BorderFactory.createEmptyBorder());
    }

    public static void smooth(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }
}
