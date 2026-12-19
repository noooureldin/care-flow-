package com.careflow.gui.theme;

import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.InputStream;

/**
 * Loads the bundled Inter typeface so the application looks the same on every machine. When a file cannot be
 * read the matching system font is used instead, so a missing resource never stops the program.
 */
final class Fonts {

    private static final String FOLDER = "/com/careflow/gui/theme/fonts/";

    private Fonts() {
    }

    static Font load(String file, int fallbackStyle) {
        try (InputStream in = Fonts.class.getResourceAsStream(FOLDER + file)) {
            if (in != null) {
                Font font = Font.createFont(Font.TRUETYPE_FONT, in);
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
                return font;
            }
        } catch (Exception ignored) {
            // fall through to the system font
        }
        return new Font("SansSerif", fallbackStyle, 12);
    }
}
