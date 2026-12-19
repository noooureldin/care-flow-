package com.careflow.gui.components;

import com.careflow.gui.theme.Theme;

import java.awt.Color;

/** The colour pair of a status badge. */
public enum Tone {
    NEUTRAL(Theme.MUTED, new Color(0xE8EEF6)),
    INFO(Theme.INFO, Theme.INFO_SOFT),
    SUCCESS(Theme.SUCCESS, Theme.SUCCESS_SOFT),
    WARNING(Theme.WARNING, Theme.WARNING_SOFT),
    DANGER(Theme.DANGER, Theme.DANGER_SOFT),
    ACCENT(Theme.ACCENT, Theme.ACCENT_SOFT),
    PURPLE(Theme.PURPLE, Theme.PURPLE_SOFT);

    public final Color foreground;
    public final Color background;

    Tone(Color foreground, Color background) {
        this.foreground = foreground;
        this.background = background;
    }
}
