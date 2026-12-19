package com.careflow.gui.components;

import com.careflow.gui.support.Formats;
import com.careflow.gui.theme.Theme;
import com.careflow.model.AppointmentStatus;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** The colour key of the schedule: one swatch per appointment status plus free and day-off. */
public class StatusLegend extends JComponent {

    public StatusLegend() {
        setPreferredSize(new Dimension(0, 26));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        g2.setFont(Theme.SMALL);
        FontMetrics fm = g2.getFontMetrics();
        int x = 0;
        for (AppointmentStatus status : new AppointmentStatus[]{AppointmentStatus.BOOKED, AppointmentStatus.CHECKED_IN,
                AppointmentStatus.IN_PROGRESS, AppointmentStatus.COMPLETED}) {
            x = swatch(g2, fm, x, Formats.tone(status).foreground, status.label(), true);
        }
        x = swatch(g2, fm, x, new Color(0xD3DDE9), "Free slot", false);
        swatch(g2, fm, x, new Color(0xB8C4D4), "Day off / not working", false);
        g2.dispose();
    }

    private static int swatch(Graphics2D g2, FontMetrics fm, int x, Color color, String label, boolean solid) {
        g2.setColor(solid ? color : new Color(color.getRed(), color.getGreen(), color.getBlue(), 120));
        g2.fillRoundRect(x, 6, 14, 14, 5, 5);
        g2.setColor(Theme.MUTED);
        g2.drawString(label, x + 20, 6 + (14 + fm.getAscent()) / 2 - 2);
        return x + 20 + fm.stringWidth(label) + 22;
    }
}
