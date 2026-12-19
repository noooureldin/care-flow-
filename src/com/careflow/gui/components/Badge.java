package com.careflow.gui.components;

import com.careflow.gui.theme.Theme;

import javax.swing.JComponent;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** A small coloured pill with text, used for statuses and priorities. */
public class Badge extends JComponent {

    private String text;
    private Tone tone;

    public Badge(String text, Tone tone) {
        set(text, tone);
        setFont(Theme.SMALL_BOLD);
    }

    public void set(String newText, Tone newTone) {
        this.text = newText;
        this.tone = newTone;
        revalidate();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(Theme.SMALL_BOLD);
        return new Dimension(fm.stringWidth(text) + 20, 22);
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        paintPill(g2, text, tone, 0, 0, getWidth(), getHeight());
        g2.dispose();
    }

    /** Shared by the badge component and the table cell renderer. */
    public static void paintPill(Graphics2D g2, String text, Tone tone, int x, int y, int w, int h) {
        g2.setColor(tone.background);
        g2.fillRoundRect(x, y, w, h, h, h);
        g2.setColor(tone.foreground);
        g2.setFont(Theme.SMALL_BOLD);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, x + (w - fm.stringWidth(text)) / 2, y + (h - fm.getHeight()) / 2 + fm.getAscent());
    }

    public static int widthOf(FontMetrics fm, String text) {
        return fm.stringWidth(text) + 20;
    }
}
