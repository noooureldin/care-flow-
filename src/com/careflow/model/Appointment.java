package com.careflow.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;

public record Appointment(
        String id,
        String patientId,
        String doctorId,
        LocalDate date,
        LocalTime startTime,
        int durationMinutes,
        AppointmentStatus status,
        String reason,
        LocalDateTime createdAt) implements Identifiable {

    public Appointment {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(patientId, "patientId");
        Objects.requireNonNull(doctorId, "doctorId");
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(startTime, "startTime");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        Invariant.atLeast(durationMinutes, 1, "Duration");
        reason = reason == null ? "" : reason;
    }

    public LocalTime endTime() {
        return startTime.plusMinutes(durationMinutes);
    }

    public boolean overlaps(LocalTime otherStart, LocalTime otherEnd) {
        return startTime.isBefore(otherEnd) && otherStart.isBefore(endTime());
    }

    public Appointment withStatus(AppointmentStatus value) {
        return new Appointment(id, patientId, doctorId, date, startTime, durationMinutes, value, reason, createdAt);
    }

    public Appointment withSlot(LocalDate newDate, LocalTime newStart) {
        return new Appointment(id, patientId, doctorId, newDate, newStart, durationMinutes, status, reason, createdAt);
    }
}
