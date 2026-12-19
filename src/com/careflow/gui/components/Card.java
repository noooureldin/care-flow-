package com.careflow.gui.components;

import com.careflow.gui.theme.Theme;

import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.BorderLayout;

/** A white rounded panel with a soft border: the building block of every screen. */
public class Card extends JPanel {

    private final int arc;

    public Card() {
        this(new BorderLayout(), 16);
    }

    public Card(LayoutManager layout, int padding) {
        super(layout);
        this.arc = 22;
        setOpaque(false);
        int pad = padding + 6;
        setBorder(new EmptyBorder(pad, pad, pad, pad));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        g2.setColor(Theme.SURFACE);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        g2.dispose();
        super.paintComponent(g);
    }
}
