package com.careflow.model;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public record Prescription(
        String id,
        String consultationId,
        String patientId,
        String doctorId,
        LocalDateTime createdAt,
        PrescriptionStatus status,
        List<PrescriptionItem> items,
        String note) implements Identifiable {

    public Prescription {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(consultationId, "consultationId");
        Objects.requireNonNull(patientId, "patientId");
        Objects.requireNonNull(doctorId, "doctorId");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(status, "status");
        items = List.copyOf(items);
        note = note == null ? "" : note;
    }

    public Prescription withItems(List<PrescriptionItem> newItems, PrescriptionStatus newStatus) {
        return new Prescription(id, consultationId, patientId, doctorId, createdAt, newStatus, newItems, note);
    }

    public Prescription rejected(String reason) {
        return new Prescription(id, consultationId, patientId, doctorId, createdAt, PrescriptionStatus.REJECTED, items, reason);
    }

    public boolean fullyDispensed() {
        return items.stream().allMatch(i -> i.remaining() == 0);
    }

    public boolean anyDispensed() {
        return items.stream().anyMatch(i -> i.dispensed() > 0);
    }
}
