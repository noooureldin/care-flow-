package com.careflow.model;

import java.util.Objects;

public record PrescriptionItem(
        String medicationId,
        String medicationName,
        String dosage,
        int timesPerDay,
        int durationDays,
        String instructions,
        int quantity,
        int dispensed) {

    public PrescriptionItem {
        Objects.requireNonNull(medicationId, "medicationId");
        Invariant.atLeast(timesPerDay, 1, "Times per day");
        Invariant.atLeast(durationDays, 1, "Duration");
        Invariant.atLeast(quantity, 1, "Quantity");
        Invariant.atLeast(dispensed, 0, "Dispensed");
        if (dispensed > quantity) {
            throw new IllegalArgumentException("Dispensed more than prescribed");
        }
    }

    public int remaining() {
        return quantity - dispensed;
    }

    public PrescriptionItem withDispensed(int total) {
        return new PrescriptionItem(medicationId, medicationName, dosage, timesPerDay, durationDays,
                instructions, quantity, total);
    }
}
