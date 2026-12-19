package com.careflow.gui.presenter;

import com.careflow.gui.support.ArabicWeek;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.function.Function;

/** Which dates the appointments screen shows for a view mode and a focus day. Holds no Swing. */
public final class CalendarRange {

    public enum Mode {
        DAY("Day"), WEEK("Week"), MONTH("Month"), LIST("List");

        private final String label;

        Mode(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    private final Function<LocalDate, String> dateFormat;
    private Mode mode = Mode.DAY;
    private LocalDate focus;

    public CalendarRange(LocalDate focus, Function<LocalDate, String> dateFormat) {
        this.focus = focus;
        this.dateFormat = dateFormat;
    }

    public Mode mode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    public LocalDate focus() {
        return focus;
    }

    public void focusOn(LocalDate day) {
        this.focus = day;
    }

    public void shift(int steps) {
        focus = switch (mode) {
            case DAY -> focus.plusDays(steps);
            case WEEK, LIST -> focus.plusWeeks(steps);
            case MONTH -> focus.plusMonths(steps);
        };
    }

    public LocalDate from() {
        return switch (mode) {
            case DAY -> focus;
            case WEEK, LIST -> ArabicWeek.startOf(focus);
            case MONTH -> YearMonth.from(focus).atDay(1);
        };
    }

    public LocalDate to() {
        return switch (mode) {
            case DAY -> focus;
            case WEEK, LIST -> ArabicWeek.startOf(focus).plusDays(6);
            case MONTH -> YearMonth.from(focus).atEndOfMonth();
        };
    }

    public String title() {
        return switch (mode) {
            case DAY -> focus.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + ", " + dateFormat.apply(focus);
            case WEEK, LIST -> dateFormat.apply(from()) + " - " + dateFormat.apply(to());
            case MONTH -> focus.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + focus.getYear();
        };
    }
}
