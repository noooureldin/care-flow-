package com.careflow.gui.presenter;

import com.careflow.model.Medication;

/** How short a medication is, as a share of its reorder level. Holds no colours; the screen picks them. */
public enum StockSeverity {
    OUT_OF_STOCK("Out of stock"),
    CRITICAL("Under 50%"),
    LOW("50–100%");

    private final String label;

    StockSeverity(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static StockSeverity of(Medication medication) {
        if (medication.stock() == 0) {
            return OUT_OF_STOCK;
        }
        return medication.stock() * 2 < medication.reorderLevel() ? CRITICAL : LOW;
    }
}
