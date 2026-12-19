package com.careflow.model;

public enum AppointmentStatus {
    BOOKED("Booked"),
    CHECKED_IN("Checked in"),
    IN_PROGRESS("In progress"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    NO_SHOW("No show");

    private final String label;

    AppointmentStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** An active appointment still occupies its time slot. */
    public boolean occupiesSlot() {
        return this != CANCELLED && this != NO_SHOW;
    }
}
