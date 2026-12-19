package com.careflow.gui.components;

import com.careflow.util.Messages;
import com.careflow.gui.theme.Theme;

import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** A flat rounded button in one of a few fixed styles. */
public class AppButton extends JButton {

    public enum Style { PRIMARY, ACCENT, SUCCESS, SECONDARY, DANGER, GHOST, SIDEBAR }

    private Style style;
    private Icons.Name icon;
    private String lockedFor;

    public AppButton(String text, Style style) {
        super(text);
        this.style = style;
        setFont(Theme.BOLD);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    /** Used by toggle-style buttons: the selected one looks primary, the others soft. */
    public void setStyleSelected(boolean selected) {
        this.style = selected ? Style.PRIMARY : Style.SECONDARY;
        repaint();
    }

    /** Draws a small icon in front of the text (or alone, when the text is empty). */
    public AppButton withIcon(Icons.Name name) {
        this.icon = name;
        return this;
    }

    /** A square button that shows only an icon. */
    public static AppButton iconOnly(Icons.Name name, String tooltip) {
        AppButton button = new AppButton("", Style.SECONDARY).withIcon(name);
        button.setToolTipText(tooltip);
        return button;
    }

    /**
     * Greys the button out for a role that may not use it. It stays clickable
     * so that pressing it explains which role can, instead of doing nothing.
     */
    public AppButton availableTo(boolean allowed, String roleName) {
        lockedFor = allowed ? null : roleName;
        if (!allowed) {
            setToolTipText("Available to: " + roleName);
        }
        return this;
    }

    /** Tells the user which role owns an action they cannot use. */
    public static void explainLocked(java.awt.Component parent, String roleName) {
        javax.swing.JOptionPane.showMessageDialog(parent,
                Messages.get("app-button.role-locked", roleName), Messages.get("app-button.role-locked-title"), javax.swing.JOptionPane.INFORMATION_MESSAGE);
    }

    @Override
    protected void fireActionPerformed(java.awt.event.ActionEvent event) {
        if (lockedFor == null) {
            super.fireActionPerformed(event);
            return;
        }
        explainLocked(this, lockedFor);
    }

    public static AppButton primary(String text) {
        return new AppButton(text, Style.PRIMARY);
    }

    public static AppButton secondary(String text) {
        return new AppButton(text, Style.SECONDARY);
    }

    public static AppButton danger(String text) {
        return new AppButton(text, Style.DANGER);
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        if (getText().isEmpty()) {
            return new Dimension(40, 40);
        }
        int extra = icon == null ? 0 : 26;
        return new Dimension(Math.max(fm.stringWidth(getText()) + 40 + extra, 96), 40);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        boolean hover = getModel().isRollover();
        boolean pressed = getModel().isPressed();
        Color fill;
        Color text;
        Color border = null;
        switch (style) {
            case ACCENT -> { fill = pressed || hover ? new Color(0x0F8D85) : Theme.ACCENT; text = Color.WHITE; }
            case SUCCESS -> { fill = pressed || hover ? new Color(0x188552) : Theme.SUCCESS; text = Color.WHITE; }
            case PRIMARY -> { fill = pressed || hover ? Theme.PRIMARY_DARK : Theme.PRIMARY; text = Color.WHITE; }
            case DANGER -> { fill = pressed || hover ? new Color(0xB91C1C) : Theme.DANGER; text = Color.WHITE; }
            case SIDEBAR -> { fill = hover ? Theme.SIDEBAR_HOVER : new Color(0, 0, 0, 0); text = Color.WHITE; border = new Color(0x2A4560); }
            case GHOST -> { fill = hover ? new Color(0xEEF2F6) : new Color(0, 0, 0, 0); text = Theme.TEXT; }
            default -> { fill = hover ? new Color(0xDCE6F2) : Theme.TAB; text = Theme.HEADLINE; }
        }
        if (!isEnabled() || lockedFor != null) {
            fill = new Color(0xEDF1F6);
            text = new Color(0xA3B1C4);
            border = null;
        }
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
        if (border != null) {
            g2.setColor(border);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
        }
        g2.setColor(text);
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        int textWidth = fm.stringWidth(getText());
        int iconWidth = icon == null ? 0 : (getText().isEmpty() ? 18 : 26);
        int start = (getWidth() - textWidth - iconWidth) / 2;
        if (icon != null) {
            Icons.paint(g2, icon, start, (getHeight() - 18) / 2, 18, text, 2f);
        }
        g2.drawString(getText(), start + iconWidth, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }
}
