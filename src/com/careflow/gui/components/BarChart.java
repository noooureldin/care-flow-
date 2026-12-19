package com.careflow.gui.components;

import com.careflow.dto.DayBar;
import com.careflow.gui.theme.Theme;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/** Weekly appointments: one rounded bar per day. Teal is completed, blue is still scheduled; a legend explains both. */
public class BarChart extends JComponent {

    private static final Color TOTAL = new Color(0x2878C8);
    private static final Color DONE = new Color(0x14A39A);

    private List<DayBar> bars = List.of();

    public void setBars(List<DayBar> newBars) {
        this.bars = newBars;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        int left = 8;
        int right = 8;
        int bottom = getHeight() - 26;
        int top = 34;
        int width = getWidth() - left - right;
        int max = Math.max(4, bars.stream().mapToInt(DayBar::total).max().orElse(0));
        max = (max + 3) / 4 * 4;
        for (int i = 0; i <= 4; i++) {
            int y = bottom - (bottom - top) * i / 4;
            g2.setColor(new Color(0xE9EFF6));
            g2.drawLine(left, y, left + width, y);
        }
        g2.setFont(Theme.SMALL);
        FontMetrics fm = g2.getFontMetrics();
        if (!bars.isEmpty()) {
            int slot = width / bars.size();
            int barWidth = Math.min(48, slot * 6 / 10);
            for (int i = 0; i < bars.size(); i++) {
                DayBar bar = bars.get(i);
                int x = left + slot * i + (slot - barWidth) / 2;
                int totalHeight = (bottom - top) * bar.total() / max;
                if (bar.total() > 0) {
                    int y = bottom - totalHeight;
                    java.awt.Shape shape = new RoundRectangle2D.Double(x, y, barWidth, totalHeight, 12, 12);
                    g2.setColor(TOTAL);
                    g2.fill(shape);
                    int doneHeight = totalHeight * bar.completed() / bar.total();
                    if (doneHeight > 0) {
                        java.awt.Shape oldClip = g2.getClip();
                        g2.clip(shape);
                        g2.setColor(DONE);
                        g2.fillRect(x, bottom - doneHeight, barWidth, doneHeight);
                        g2.setClip(oldClip);
                    }
                    g2.setColor(Theme.HEADLINE);
                    g2.setFont(Theme.BOLD);
                    String count = String.valueOf(bar.total());
                    g2.drawString(count, x + (barWidth - g2.getFontMetrics().stringWidth(count)) / 2, bottom - totalHeight - 6);
                    g2.setFont(Theme.SMALL);
                }
                g2.setColor(Theme.MUTED);
                g2.drawString(bar.label(), x + (barWidth - fm.stringWidth(bar.label())) / 2, getHeight() - 6);
            }
        }
        legend(g2, 8, 8);
        g2.dispose();
    }

    private static void legend(Graphics2D g2, int x, int y) {
        g2.setFont(Theme.SMALL);
        FontMetrics fm = g2.getFontMetrics();
        String[] names = {"Completed", "Scheduled"};
        Color[] colors = {DONE, TOTAL};
        int cursor = x;
        for (int i = 0; i < names.length; i++) {
            g2.setColor(colors[i]);
            g2.fillRoundRect(cursor, y + 3, 12, 12, 4, 4);
            g2.setColor(Theme.MUTED);
            g2.drawString(names[i], cursor + 18, y + 3 + fm.getAscent() - 1);
            cursor += 18 + fm.stringWidth(names[i]) + 22;
        }
    }
}
