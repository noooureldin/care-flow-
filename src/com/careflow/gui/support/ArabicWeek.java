package com.careflow.gui.support;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Locale;

/** The week as it is counted in Egypt: it starts on Saturday and ends on Friday. */
public final class ArabicWeek {

    public static final DayOfWeek FIRST_DAY = DayOfWeek.SATURDAY;
    private static final List<DayOfWeek> ORDER = List.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);

    private ArabicWeek() {
    }

    public static LocalDate startOf(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(FIRST_DAY));
    }

    /** Saturday first, Friday last. */
    public static List<DayOfWeek> days() {
        return ORDER;
    }

    /** Position of the day in the week: 0 for Saturday up to 6 for Friday. */
    public static int index(DayOfWeek day) {
        return ORDER.indexOf(day);
    }

    public static String shortName(DayOfWeek day) {
        return day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
    }
}
