package com.careflow.model;

public enum QueueStatus {
    WAITING("Waiting"),
    CALLED("Called"),
    IN_CONSULTATION("In consultation"),
    COMPLETED("Completed"),
    MISSED("Missed");

    private final String label;

    QueueStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean isActive() {
        return this == WAITING || this == CALLED || this == IN_CONSULTATION;
    }
}
