package com.careflow.model;

public enum PrescriptionStatus {
    PENDING("Pending"),
    PARTIALLY_DISPENSED("Partially dispensed"),
    DISPENSED("Dispensed"),
    REJECTED("Rejected");

    private final String label;

    PrescriptionStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean awaitsDispensing() {
        return this == PENDING || this == PARTIALLY_DISPENSED;
    }
}
