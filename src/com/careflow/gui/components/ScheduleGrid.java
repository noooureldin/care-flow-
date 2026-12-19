package com.careflow.gui.components;

import com.careflow.dto.SlotView;
import com.careflow.gui.support.Formats;
import com.careflow.gui.theme.Theme;
import com.careflow.model.AppointmentStatus;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Time rows against columns. A column is a doctor (day view) or a day (week view). Booked slots are coloured by
 * appointment status, free slots can be clicked to book, and hours a doctor does not work are hatched.
 */
public class ScheduleGrid extends JComponent {

    /** One column of the grid. {@code key} tells the screen what the column stands for. */
    public record Column(String title, String subtitle, boolean highlight, boolean dayOff, List<SlotView> slots,
                         Object key, boolean showDoctorName) {
        public Column(String title, String subtitle, boolean highlight, boolean dayOff, List<SlotView> slots,
                      Object key) {
            this(title, subtitle, highlight, dayOff, slots, key, false);
        }
    }

    private record PositionedSlot(SlotView slot, int lane, int laneCount) {
    }

    private static final double PX_PER_MINUTE = 1.7;
    private static final int HEAD = 62;
    private static final int TIME_COL = 66;

    private List<Column> columns = List.of();
    private LocalTime first = LocalTime.of(8, 0);
    private int totalMinutes = 60;
    private BiConsumer<Column, SlotView> onClick = (c, s) -> { };
    private Point hover;

    public ScheduleGrid() {
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                click(e.getPoint());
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

    public void onCellClick(BiConsumer<Column, SlotView> listener) {
        this.onClick = listener;
    }

    /** {@code extraRows} are time rows to show even when no column has a slot there (for example a day off). */
    public void setColumns(List<Column> newColumns, List<LocalTime> extraRows) {
        this.columns = newColumns;
        LocalTime min = null;
        LocalTime max = null;
        for (LocalTime t : extraRows) {
            min = min == null || t.isBefore(min) ? t : min;
            LocalTime end = t.plusMinutes(30);
            max = max == null || (end.isAfter(max) && end.isAfter(t)) ? end : max;
        }
        for (Column c : newColumns) {
            for (SlotView s : c.slots()) {
                min = min == null || s.start().isBefore(min) ? s.start() : min;
                max = max == null || (s.end().isAfter(max) && s.end().isAfter(s.start())) ? s.end() : max;
            }
        }
        if (min == null) {
            min = LocalTime.of(9, 0);
            max = LocalTime.of(17, 0);
        }
        this.first = LocalTime.of(min.getHour(), 0);
        int endMinute = max.getHour() * 60 + max.getMinute();
        if (max.equals(LocalTime.MIDNIGHT) || endMinute <= first.getHour() * 60) {
            endMinute = 24 * 60;
        }
        this.totalMinutes = ((endMinute + 59) / 60) * 60 - first.getHour() * 60;
        revalidate();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(640, HEAD + (int) (totalMinutes * PX_PER_MINUTE) + 8);
    }

    private static List<PositionedSlot> layoutSlots(Column column) {
        List<SlotView> slots = column.slots().stream()
                .sorted(Comparator.comparing(SlotView::start).thenComparing(SlotView::end))
                .toList();
        List<PositionedSlot> positioned = new ArrayList<>();
        int first = 0;
        while (first < slots.size()) {
            int after = first + 1;
            LocalTime groupEnd = slots.get(first).end();
            while (after < slots.size() && slots.get(after).start().isBefore(groupEnd)) {
                if (slots.get(after).end().isAfter(groupEnd)) {
                    groupEnd = slots.get(after).end();
                }
                after++;
            }

            List<LocalTime> laneEnds = new ArrayList<>();
            int[] lanes = new int[after - first];
            for (int i = first; i < after; i++) {
                SlotView slot = slots.get(i);
                int lane = 0;
                while (lane < laneEnds.size() && slot.start().isBefore(laneEnds.get(lane))) {
                    lane++;
                }
                if (lane == laneEnds.size()) {
                    laneEnds.add(slot.end());
                } else {
                    laneEnds.set(lane, slot.end());
                }
                lanes[i - first] = lane;
            }
            int laneCount = laneEnds.size();
            for (int i = first; i < after; i++) {
                positioned.add(new PositionedSlot(slots.get(i), lanes[i - first], laneCount));
            }
            first = after;
        }
        return positioned;
    }

    private int yOf(LocalTime time) {
        int minutes = time.getHour() * 60 + time.getMinute() - first.getHour() * 60;
        return HEAD + (int) (minutes * PX_PER_MINUTE);
    }

    private int columnWidth() {
        return columns.isEmpty() ? 1 : Math.max(1, (getWidth() - TIME_COL) / columns.size());
    }

    private void click(Point p) {
        if (columns.isEmpty() || p.x < TIME_COL || p.y < HEAD) {
            return;
        }
        int col = (p.x - TIME_COL) / columnWidth();
        if (col >= columns.size()) {
            return;
        }
        int minute = (int) ((p.y - HEAD) / PX_PER_MINUTE) + first.getHour() * 60;
        if (minute >= 24 * 60) {
            return;
        }
        Column column = columns.get(col);
        int columnX = TIME_COL + col * columnWidth();
        int withinColumn = p.x - columnX;
        LocalTime time = LocalTime.of(minute / 60, minute % 60);
        for (PositionedSlot positioned : layoutSlots(column)) {
            SlotView slot = positioned.slot();
            int laneStart = columnWidth() * positioned.lane() / positioned.laneCount();
            int laneEnd = columnWidth() * (positioned.lane() + 1) / positioned.laneCount();
            if (!time.isBefore(slot.start()) && time.isBefore(slot.end())
                    && withinColumn >= laneStart && withinColumn < laneEnd
                    && (slot.occupant() != null || slot.bookable())) {
                onClick.accept(column, slot);
                return;
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        g2.setColor(Theme.SURFACE);
        g2.fillRect(0, 0, getWidth(), getHeight());
        if (columns.isEmpty()) {
            g2.dispose();
            return;
        }
        int colWidth = columnWidth();
        for (int c = 0; c < columns.size(); c++) {
            paintHeader(g2, columns.get(c), TIME_COL + c * colWidth, colWidth);
        }
        g2.setFont(Theme.SMALL);
        FontMetrics fm = g2.getFontMetrics();
        int bodyHeight = (int) (totalMinutes * PX_PER_MINUTE);
        for (int c = 0; c < columns.size(); c++) {
            hatch(g2, TIME_COL + c * colWidth + 3, HEAD, colWidth - 6, bodyHeight);
        }
        for (int m = 0; m <= totalMinutes; m += 30) {
            int y = HEAD + (int) (m * PX_PER_MINUTE);
            boolean hour = m % 60 == 0;
            g2.setColor(hour ? Theme.BORDER : new Color(0xEEF3F8));
            g2.drawLine(TIME_COL - 6, y, getWidth(), y);
            if (m < totalMinutes) {
                int total = first.getHour() * 60 + m;
                g2.setColor(hour ? Theme.TEXT : Theme.MUTED);
                g2.drawString(String.format("%02d:%02d", total / 60 % 24, total % 60), 10, y + fm.getAscent() + 2);
            }
        }
        for (int c = 0; c < columns.size(); c++) {
            Column column = columns.get(c);
            if (column.dayOff()) {
                continue;
            }
            for (PositionedSlot positioned : layoutSlots(column)) {
                int laneX = TIME_COL + c * colWidth + colWidth * positioned.lane() / positioned.laneCount();
                int laneEnd = TIME_COL + c * colWidth
                        + colWidth * (positioned.lane() + 1) / positioned.laneCount();
                paintSlot(g2, positioned.slot(), laneX, laneEnd - laneX, column.showDoctorName());
            }
        }
        g2.dispose();
    }

    private void paintHeader(Graphics2D g2, Column column, int x, int w) {
        g2.setFont(Theme.BOLD);
        g2.setColor(column.highlight() ? Theme.PRIMARY : Theme.HEADLINE);
        FontMetrics fm = g2.getFontMetrics();
        String title = clip(column.title(), fm, w - 12);
        g2.drawString(title, x + (w - fm.stringWidth(title)) / 2, 22);
        g2.setFont(Theme.SMALL);
        fm = g2.getFontMetrics();
        g2.setColor(Theme.MUTED);
        String subtitle = clip(column.subtitle(), fm, w - 12);
        g2.drawString(subtitle, x + (w - fm.stringWidth(subtitle)) / 2, 40);
        if (column.dayOff()) {
            Badge.paintPill(g2, "Day off", Tone.NEUTRAL, x + (w - 58) / 2, 44, 58, 16);
        }
        if (column.highlight()) {
            g2.setColor(Theme.PRIMARY);
            g2.fillRoundRect(x + 8, HEAD - 4, w - 16, 3, 3, 3);
        }
    }

    private static String clip(String text, FontMetrics fm, int width) {
        if (fm.stringWidth(text) <= width) {
            return text;
        }
        String cut = text;
        while (cut.length() > 1 && fm.stringWidth(cut + "…") > width) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut + "…";
    }

    private void paintSlot(Graphics2D g2, SlotView slot, int x, int w, boolean showDoctorName) {
        int cx = x + 3;
        int cy = yOf(slot.start()) + 1;
        int cw = w - 6;
        int ch = Math.max(14, yOf(slot.end()) - yOf(slot.start()) - 2);
        boolean hovered = hover != null && hover.x >= cx && hover.x < cx + cw && hover.y >= cy && hover.y < cy + ch;
        if (slot.occupant() != null) {
            AppointmentStatus status = slot.occupant().appointment().status();
            Color accent = Formats.tone(status).foreground;
            g2.setColor(mix(accent, Color.WHITE, 0.2f));
            g2.fillRoundRect(cx, cy, cw, ch, 10, 10);
            g2.setColor(accent);
            g2.fillRoundRect(cx, cy, 5, ch, 5, 5);
            java.awt.Shape clip = g2.getClip();
            g2.clipRect(cx + 10, cy, cw - 12, ch);
            g2.setColor(mix(accent, Color.BLACK, 0.35f));
            g2.setFont(Theme.BOLD.deriveFont(12.5f));
            FontMetrics fm = g2.getFontMetrics();
            if (showDoctorName && ch >= 48) {
                g2.drawString(clip(slot.occupant().patientName(), fm, cw - 18), cx + 12, cy + 15);
                g2.setFont(Theme.SMALL.deriveFont(10f));
                fm = g2.getFontMetrics();
                g2.drawString(clip(slot.occupant().doctorName(), fm, cw - 18), cx + 12, cy + 28);
                g2.drawString(clip(status.label(), fm, cw - 18), cx + 12, cy + 41);
            } else if (ch >= 40) {
                String patient = slot.occupant().patientName();
                if (showDoctorName) {
                    patient += " \u2022 " + slot.occupant().doctorName();
                }
                g2.drawString(clip(patient, fm, cw - 18), cx + 12, cy + 17);
                g2.setFont(Theme.SMALL.deriveFont(11f));
                fm = g2.getFontMetrics();
                g2.drawString(clip(status.label(), fm, cw - 18), cx + 12, cy + 32);
            } else {
                String patient = slot.occupant().patientName();
                if (showDoctorName) {
                    patient += " \u2022 " + slot.occupant().doctorName();
                }
                g2.drawString(clip(patient + " \u2022 " + status.label(), fm, cw - 18), cx + 12,
                        cy + (ch + fm.getAscent()) / 2 - 2);
            }
            g2.setClip(clip);
        } else if (slot.bookable()) {
            g2.setColor(hovered ? Theme.PRIMARY_SOFT : Theme.SURFACE);
            g2.fillRoundRect(cx, cy, cw, ch, 10, 10);
            g2.setColor(hovered ? Theme.PRIMARY : new Color(0xD7E1ED));
            g2.drawRoundRect(cx, cy, cw, ch, 10, 10);
            if (hovered) {
                g2.setFont(Theme.SMALL_BOLD);
                g2.setColor(Theme.PRIMARY_DARK);
                String text = "+ Book " + Formats.time(slot.start());
                g2.drawString(text, cx + (cw - g2.getFontMetrics().stringWidth(text)) / 2,
                        cy + (ch + g2.getFontMetrics().getAscent()) / 2 - 2);
            }
        } else {
            g2.setColor(new Color(0xF3F6FA));
            g2.fillRoundRect(cx, cy, cw, ch, 10, 10);
            g2.setColor(new Color(0xE3EAF2));
            g2.drawRoundRect(cx, cy, cw, ch, 10, 10);
        }
    }

    /** Diagonal stripes on grey: time the doctor does not work. */
    private static void hatch(Graphics2D g2, int x, int y, int w, int h) {
        java.awt.Shape old = g2.getClip();
        g2.clip(new java.awt.geom.RoundRectangle2D.Double(x, y, w, h, 10, 10));
        g2.setColor(new Color(0xF1F4F8));
        g2.fillRect(x, y, w, h);
        g2.setColor(new Color(0xE0E6EE));
        g2.setStroke(new BasicStroke(1f));
        for (int i = -h; i < w; i += 9) {
            g2.drawLine(x + i, y + h, x + i + h, y);
        }
        g2.setClip(old);
    }

    private static Color mix(Color a, Color b, float shareOfA) {
        return new Color(
                Math.round(a.getRed() * shareOfA + b.getRed() * (1 - shareOfA)),
                Math.round(a.getGreen() * shareOfA + b.getGreen() * (1 - shareOfA)),
                Math.round(a.getBlue() * shareOfA + b.getBlue() * (1 - shareOfA)));
    }
}
