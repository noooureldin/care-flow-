package com.careflow.dto;

import java.time.LocalTime;

/** One bookable time slot of a doctor on a given day. */
public record SlotView(LocalTime start, LocalTime end, boolean free, boolean inPast, AppointmentView occupant) {

    public boolean bookable() {
        return free && !inPast;
    }
}
