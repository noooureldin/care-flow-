package com.careflow.gui.components;

import com.careflow.gui.theme.Theme;

import javax.swing.JComponent;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** An on/off toggle with a label, drawn as a sliding pill. */
public class Switch extends JComponent {

    private final String label;
    private final List<ActionListener> listeners = new ArrayList<>();
    private boolean on;

    public Switch(String label) {
        this.label = label;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(Theme.BODY);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (isEnabled()) {
                    setSelected(!on);
                    listeners.forEach(l -> l.actionPerformed(new java.awt.event.ActionEvent(Switch.this, 0, "toggle")));
                }
            }
        });
    }

    public boolean isSelected() {
        return on;
    }

    public void setSelected(boolean value) {
        this.on = value;
        repaint();
    }

    public void addActionListener(ActionListener listener) {
        listeners.add(listener);
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(46 + 10 + fm.stringWidth(label), 40);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        int y = (getHeight() - 24) / 2;
        g2.setColor(on ? Theme.PRIMARY : new java.awt.Color(0xC5D1E0));
        g2.fillRoundRect(0, y, 44, 24, 24, 24);
        g2.setColor(java.awt.Color.WHITE);
        g2.fillOval(on ? 22 : 2, y + 2, 20, 20);
        g2.setColor(Theme.TEXT);
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(label, 56, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }
}
