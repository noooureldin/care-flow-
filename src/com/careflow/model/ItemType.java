package com.careflow.model;

public enum ItemType {
    CONSULTATION("Consultation"),
    TEST("Test"),
    MEDICATION("Medication"),
    SERVICE("Service");

    private final String label;

    ItemType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
