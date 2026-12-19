package com.careflow.gui.components;

import com.careflow.dto.AppointmentView;
import com.careflow.gui.support.ArabicWeek;
import com.careflow.gui.support.Formats;
import com.careflow.gui.theme.Theme;
import com.careflow.model.AppointmentStatus;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** A month calendar, Saturday first. Each day shows how many appointments it holds, split by status colour. */
public class MonthGrid extends JComponent {

    private static final int HEAD = 34;

    private YearMonth month = YearMonth.now();
    private Map<LocalDate, List<AppointmentView>> byDay = Map.of();
    private Predicate<LocalDate> dayOff = d -> false;
    private Consumer<LocalDate> onPick = d -> { };
    private Point hover;

    public MonthGrid() {
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                LocalDate day = dayAt(e.getPoint());
                if (day != null) {
                    onPick.accept(day);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = null;
                repaint();
            }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                hover = e.getPoint();
                repaint();
            }
        });
    }

    public void onDayPicked(Consumer<LocalDate> listener) {
        this.onPick = listener;
    }

    public void setMonth(YearMonth shown, Map<LocalDate, List<AppointmentView>> appointmentsByDay, Predicate<LocalDate> isDayOff) {
        this.month = shown;
        this.byDay = appointmentsByDay;
        this.dayOff = isDayOff;
        revalidate();
        repaint();
    }

    private LocalDate first() {
        return ArabicWeek.startOf(month.atDay(1));
    }

    private int weeks() {
        long days = java.time.temporal.ChronoUnit.DAYS.between(first(), month.atEndOfMonth()) + 1;
        return (int) Math.ceil(days / 7.0);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(640, HEAD + weeks() * 96);
    }

    private LocalDate dayAt(Point p) {
        if (p.y < HEAD) {
            return null;
        }
        int w = getWidth() / 7;
        int h = (getHeight() - HEAD) / weeks();
        int col = Math.min(6, p.x / Math.max(1, w));
        int row = (p.y - HEAD) / Math.max(1, h);
        LocalDate day = first().plusDays(row * 7L + col);
        return YearMonth.from(day).equals(month) ? day : null;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        g2.setColor(Theme.SURFACE);
        g2.fillRect(0, 0, getWidth(), getHeight());
        int w = getWidth() / 7;
        int rows = weeks();
        int h = (getHeight() - HEAD) / rows;
        g2.setFont(Theme.SMALL_BOLD);
        FontMetrics fm = g2.getFontMetrics();
        for (int c = 0; c < 7; c++) {
            String name = ArabicWeek.shortName(ArabicWeek.days().get(c)).toUpperCase();
            g2.setColor(Theme.MUTED);
            g2.drawString(name, c * w + (w - fm.stringWidth(name)) / 2, 22);
        }
        LocalDate cursor = first();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < 7; c++) {
                paintDay(g2, cursor, c * w + 3, HEAD + r * h + 3, w - 6, h - 6);
                cursor = cursor.plusDays(1);
            }
        }
        g2.dispose();
    }

    private void paintDay(Graphics2D g2, LocalDate day, int x, int y, int w, int h) {
        if (!YearMonth.from(day).equals(month)) {
            return;
        }
        boolean hovered = hover != null && hover.x >= x && hover.x < x + w && hover.y >= y && hover.y < y + h;
        boolean today = day.equals(LocalDate.now());
        boolean off = dayOff.test(day);
        g2.setColor(hovered ? Theme.PRIMARY_SOFT : off ? new Color(0xF1F4F8) : new Color(0xF7FAFD));
        g2.fillRoundRect(x, y, w, h, 14, 14);
        g2.setColor(today ? Theme.PRIMARY : Theme.BORDER);
        g2.drawRoundRect(x, y, w, h, 14, 14);
        g2.setFont(Theme.BOLD);
        g2.setColor(today ? Theme.PRIMARY : off ? Theme.MUTED : Theme.HEADLINE);
        g2.drawString(String.valueOf(day.getDayOfMonth()), x + 12, y + 22);
        if (off) {
            Badge.paintPill(g2, "Off", Tone.NEUTRAL, x + w - 40, y + 8, 30, 16);
            return;
        }
        List<AppointmentView> list = byDay.getOrDefault(day, List.of());
        Map<AppointmentStatus, Integer> counts = new EnumMap<>(AppointmentStatus.class);
        for (AppointmentView v : list) {
            if (v.appointment().status().occupiesSlot() || v.appointment().status() == AppointmentStatus.COMPLETED) {
                counts.merge(v.appointment().status(), 1, Integer::sum);
            }
        }
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        if (total == 0) {
            return;
        }
        g2.setFont(Theme.SMALL);
        g2.setColor(Theme.MUTED);
        g2.drawString(total + (total == 1 ? " appointment" : " appointments"), x + 12, y + 42);
        int dotX = x + 12;
        for (Map.Entry<AppointmentStatus, Integer> entry : counts.entrySet()) {
            g2.setColor(Formats.tone(entry.getKey()).foreground);
            for (int i = 0; i < Math.min(entry.getValue(), 6) && dotX < x + w - 14; i++) {
                g2.fillOval(dotX, y + h - 22, 10, 10);
                dotX += 14;
            }
        }
    }
}
