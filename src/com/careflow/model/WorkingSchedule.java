package com.careflow.model;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** The days, hours and appointment length a doctor works with. */
public record WorkingSchedule(Set<DayOfWeek> days, LocalTime start, LocalTime end, int slotMinutes) {

    public WorkingSchedule {
        Objects.requireNonNull(days, "days");
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (slotMinutes <= 0) {
            throw new IllegalArgumentException("Slot length must be positive");
        }
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("Working hours must start before they end");
        }
        days = days.isEmpty() ? EnumSet.noneOf(DayOfWeek.class) : EnumSet.copyOf(days);
    }

    public boolean worksOn(LocalDate date) {
        return days.contains(date.getDayOfWeek());
    }

    /** True when an appointment of {@code minutes} starting at {@code time} fits inside the working hours. */
    public boolean covers(LocalTime time, int minutes) {
        LocalTime finish = time.plusMinutes(minutes);
        return !time.isBefore(start) && !finish.isBefore(time) && !finish.isAfter(end);
    }

    /** Appointments start on the slot grid: start, start + slot, start + 2 slots, ... */
    public boolean isOnSlotGrid(LocalTime time) {
        long offset = Duration.between(start, time).toMinutes();
        return offset >= 0 && offset % slotMinutes == 0;
    }

    public List<LocalTime> slotStarts() {
        List<LocalTime> starts = new ArrayList<>();
        for (LocalTime t = start; !t.plusMinutes(slotMinutes).isAfter(end); t = t.plusMinutes(slotMinutes)) {
            starts.add(t);
        }
        return starts;
    }
}
