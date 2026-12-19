package com.careflow.gui.components;

import com.careflow.gui.theme.Theme;

import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.JRootPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Component;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** A short confirmation that fades away on its own, shown at the bottom right of the window. */
public final class Toast extends JComponent {

    private final String message;
    private final boolean error;

    private Toast(String message, boolean error) {
        this.message = message;
        this.error = error;
        setFont(Theme.BOLD);
    }

    public static void success(Component anywhere, String message) {
        show(anywhere, new Toast(message, false));
    }

    public static void error(Component anywhere, String message) {
        show(anywhere, new Toast(message, true));
    }

    private static void show(Component anywhere, Toast toast) {
        JRootPane root = SwingUtilities.getRootPane(anywhere);
        if (root == null) {
            return;
        }
        JLayeredPane layer = root.getLayeredPane();
        FontMetrics fm = toast.getFontMetrics(toast.getFont());
        int w = fm.stringWidth(toast.message) + 56;
        toast.setBounds(layer.getWidth() - w - 24, layer.getHeight() - 70, w, 42);
        layer.add(toast, JLayeredPane.POPUP_LAYER);
        layer.repaint();
        Timer timer = new Timer(2800, e -> {
            layer.remove(toast);
            layer.repaint();
        });
        timer.setRepeats(false);
        timer.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        g2.setColor(error ? Theme.DANGER : new java.awt.Color(0x0F172A));
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
        g2.setColor(error ? java.awt.Color.WHITE : new java.awt.Color(0x5EEAD4));
        g2.fillOval(16, getHeight() / 2 - 4, 8, 8);
        g2.setColor(java.awt.Color.WHITE);
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(message, 36, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }
}
