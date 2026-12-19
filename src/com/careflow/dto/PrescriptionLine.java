package com.careflow.dto;

public record PrescriptionLine(
        String medicationId,
        String dosage,
        Integer timesPerDay,
        Integer durationDays,
        String instructions,
        Integer quantity) {
}
