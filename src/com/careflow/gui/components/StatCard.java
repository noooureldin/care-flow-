package com.careflow.gui.components;

import com.careflow.gui.theme.Theme;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** A headline number with a caption. With an icon it is a dashboard tile; without, a compact counter. */
public class StatCard extends Card {

    private final JLabel value = new JLabel("0");
    private final JLabel caption = new JLabel(" ");

    public StatCard(String title, Color accent, Icons.Name icon) {
        super(new BorderLayout(), 12);
        JLabel heading = new JLabel(title);
        heading.setFont(Theme.BOLD.deriveFont(14f));
        heading.setForeground(Theme.HEADLINE);
        value.setFont(Theme.BIG_NUMBER);
        value.setForeground(icon == null ? accent : Theme.HEADLINE);
        caption.setFont(Theme.SMALL);
        caption.setForeground(Theme.MUTED);

        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setOpaque(false);
        if (icon != null) {
            top.add(new Tile(accent, icon), BorderLayout.WEST);
        }
        top.add(heading, BorderLayout.CENTER);

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        top.setAlignmentX(0f);
        value.setAlignmentX(0f);
        caption.setAlignmentX(0f);
        stack.add(top);
        stack.add(Box.createVerticalStrut(icon == null ? 14 : 10));
        stack.add(value);
        stack.add(Box.createVerticalStrut(2));
        stack.add(caption);
        add(stack, BorderLayout.CENTER);
    }

    public void show(String number, String subtitle) {
        value.setText(number);
        caption.setText(subtitle == null || subtitle.isEmpty() ? " " : subtitle);
    }

    /** The coloured rounded square holding the icon. */
    private static final class Tile extends JComponent {
        private final Color colour;
        private final Icons.Name icon;

        Tile(Color colour, Icons.Name icon) {
            this.colour = colour;
            this.icon = icon;
            setPreferredSize(new Dimension(46, 46));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setColor(colour);
            g2.fillRoundRect(0, 0, 45, 45, 16, 16);
            Icons.paint(g2, icon, 11, 11, 24, Color.WHITE, 2.2f);
            g2.dispose();
        }
    }
}
