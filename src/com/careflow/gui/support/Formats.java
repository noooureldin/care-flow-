package com.careflow.gui.support;

import com.careflow.gui.components.Tone;
import com.careflow.model.AppointmentStatus;
import com.careflow.model.InvoiceStatus;
import com.careflow.model.Priority;
import com.careflow.model.QueueStatus;
import com.careflow.model.StockLevel;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Display formatting and the status-to-colour mapping, kept out of the screens. */
public final class Formats {

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");
    public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE dd MMM");
    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private Formats() {
    }

    public static String date(LocalDate d) {
        return d == null ? "" : DATE.format(d);
    }

    public static String time(LocalTime t) {
        return t == null ? "" : TIME.format(t);
    }

    public static String dateTime(LocalDateTime t) {
        return t == null ? "" : DATE_TIME.format(t);
    }

    public static Tone tone(AppointmentStatus s) {
        return switch (s) {
            case BOOKED -> Tone.INFO;
            case CHECKED_IN -> Tone.WARNING;
            case IN_PROGRESS -> Tone.ACCENT;
            case COMPLETED -> Tone.SUCCESS;
            case CANCELLED -> Tone.NEUTRAL;
            case NO_SHOW -> Tone.DANGER;
        };
    }

    public static Tone tone(QueueStatus s) {
        return switch (s) {
            case WAITING -> Tone.WARNING;
            case CALLED -> Tone.INFO;
            case IN_CONSULTATION -> Tone.ACCENT;
            case COMPLETED -> Tone.SUCCESS;
            case MISSED -> Tone.DANGER;
        };
    }

    public static Tone tone(Priority p) {
        return switch (p) {
            case NORMAL -> Tone.NEUTRAL;
            case HIGH -> Tone.WARNING;
            case URGENT -> Tone.DANGER;
        };
    }

    public static Tone tone(InvoiceStatus s) {
        return switch (s) {
            case UNPAID -> Tone.DANGER;
            case PARTIALLY_PAID -> Tone.WARNING;
            case PAID -> Tone.SUCCESS;
        };
    }

    public static Tone tone(StockLevel s) {
        return switch (s) {
            case IN_STOCK -> Tone.SUCCESS;
            case LOW_STOCK -> Tone.WARNING;
            case OUT_OF_STOCK -> Tone.DANGER;
        };
    }
}
