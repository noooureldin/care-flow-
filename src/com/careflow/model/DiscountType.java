package com.careflow.model;

public enum DiscountType {
    PERCENTAGE("Percentage"),
    FIXED("Fixed amount");

    private final String label;

    DiscountType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
