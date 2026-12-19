package com.careflow.model;

public enum PaymentMethod {
    CASH("Cash"),
    CARD("Card"),
    TRANSFER("Bank transfer");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
