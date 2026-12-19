package com.careflow.gui.components;

import com.careflow.gui.support.ArabicWeek;
import com.careflow.gui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;

/** A date input: type yyyy-MM-dd or pick from a month calendar. Empty text means "no date". */
public class DateField extends JPanel {

    private final JTextField text = Fields.text(10);
    private Consumer<Optional<LocalDate>> onChange = d -> { };

    public DateField(LocalDate initial) {
        super(new BorderLayout(6, 0));
        setOpaque(false);
        text.setText(initial == null ? "" : initial.toString());
        AppButton pick = AppButton.iconOnly(Icons.Name.CALENDAR, "Pick a date");
        pick.addActionListener(e -> openCalendar(pick));
        add(text, BorderLayout.CENTER);
        add(pick, BorderLayout.EAST);
        text.addActionListener(e -> onChange.accept(date()));
    }

    /** The parsed date, or empty if the field is blank or not a valid yyyy-MM-dd date. */
    public Optional<LocalDate> date() {
        try {
            return text.getText().isBlank() ? Optional.empty() : Optional.of(LocalDate.parse(text.getText().trim()));
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }

    /** True when the user typed something that is not a date (so the form can say so). */
    public boolean isMalformed() {
        return !text.getText().isBlank() && date().isEmpty();
    }

    public LocalDate dateOrNull() {
        return date().orElse(null);
    }

    public void setDate(LocalDate date) {
        text.setText(date == null ? "" : date.toString());
        onChange.accept(Optional.ofNullable(date));
    }

    public void onChange(Consumer<Optional<LocalDate>> listener) {
        this.onChange = listener;
    }

    private void openCalendar(JButton anchor) {
        JPopupMenu popup = new JPopupMenu();
        popup.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        YearMonth[] shown = {YearMonth.from(date().orElse(LocalDate.now()))};
        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.setBackground(Theme.SURFACE);
        body.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        Runnable[] render = new Runnable[1];
        render[0] = () -> {
            body.removeAll();
            JPanel top = new JPanel(new BorderLayout());
            top.setOpaque(false);
            AppButton prev = AppButton.iconOnly(Icons.Name.ARROW_LEFT, "Previous month");
            AppButton next = AppButton.iconOnly(Icons.Name.ARROW_RIGHT, "Next month");
            prev.addActionListener(e -> { shown[0] = shown[0].minusMonths(1); render[0].run(); });
            next.addActionListener(e -> { shown[0] = shown[0].plusMonths(1); render[0].run(); });
            JLabel month = new JLabel(shown[0].getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + shown[0].getYear(),
                    JLabel.CENTER);
            month.setFont(Theme.BOLD.deriveFont(15f));
            month.setForeground(Theme.HEADLINE);
            top.add(prev, BorderLayout.WEST);
            top.add(month, BorderLayout.CENTER);
            top.add(next, BorderLayout.EAST);
            JPanel grid = new JPanel(new GridLayout(0, 7, 2, 2));
            grid.setOpaque(false);
            for (DayOfWeek d : ArabicWeek.days()) {
                JLabel l = new JLabel(ArabicWeek.shortName(d).substring(0, 2), JLabel.CENTER);
                l.setFont(Theme.SMALL_BOLD);
                l.setForeground(Theme.MUTED);
                grid.add(l);
            }
            int offset = ArabicWeek.index(shown[0].atDay(1).getDayOfWeek());
            for (int i = 0; i < offset; i++) {
                grid.add(new JLabel());
            }
            LocalDate chosen = date().orElse(null);
            for (int day = 1; day <= shown[0].lengthOfMonth(); day++) {
                LocalDate value = shown[0].atDay(day);
                grid.add(new DayCell(day, value.equals(LocalDate.now()), value.equals(chosen), () -> {
                    setDate(value);
                    popup.setVisible(false);
                }));
            }
            body.add(top, BorderLayout.NORTH);
            body.add(grid, BorderLayout.CENTER);
            body.revalidate();
            body.repaint();
            popup.pack();
        };
        render[0].run();
        body.setPreferredSize(new java.awt.Dimension(7 * 40 + 12 * 2 + 12, 6 * 40 + 70));
        popup.add(body);
        popup.show(anchor, anchor.getWidth() - body.getPreferredSize().width, anchor.getHeight() + 4);
    }

    /** One day of the picker: a round highlight for the chosen day, an outline for today. */
    private static final class DayCell extends javax.swing.JComponent {
        private final int day;
        private final boolean today;
        private final boolean selected;
        private boolean hover;

        DayCell(int day, boolean today, boolean selected, Runnable onPick) {
            this.day = day;
            this.today = today;
            this.selected = selected;
            setPreferredSize(new java.awt.Dimension(38, 36));
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseClicked(java.awt.event.MouseEvent e) { onPick.run(); }
                @Override public void mouseEntered(java.awt.event.MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(java.awt.event.MouseEvent e) { hover = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            Theme.smooth(g2);
            int d = Math.min(getWidth(), getHeight()) - 2;
            int x = (getWidth() - d) / 2;
            int y = (getHeight() - d) / 2;
            if (selected) {
                g2.setColor(Theme.PRIMARY);
                g2.fillOval(x, y, d, d);
            } else if (hover) {
                g2.setColor(Theme.PRIMARY_SOFT);
                g2.fillOval(x, y, d, d);
            }
            if (today && !selected) {
                g2.setColor(Theme.PRIMARY);
                g2.drawOval(x, y, d - 1, d - 1);
            }
            g2.setFont(selected ? Theme.BOLD : Theme.BODY);
            g2.setColor(selected ? java.awt.Color.WHITE : today ? Theme.PRIMARY : Theme.TEXT);
            String text = String.valueOf(day);
            java.awt.FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, (getWidth() - fm.stringWidth(text)) / 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}
