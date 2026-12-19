package com.careflow.model;

public enum StockLevel {
    IN_STOCK("In stock"),
    LOW_STOCK("Low stock"),
    OUT_OF_STOCK("Out of stock");

    private final String label;

    StockLevel(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
