package com.careflow.model;

import java.time.LocalDateTime;
import java.util.Objects;

public record QueueEntry(
        String id,
        String appointmentId,
        String patientId,
        String doctorId,
        String token,
        Priority priority,
        LocalDateTime queuedAt,
        QueueStatus status,
        LocalDateTime calledAt,
        int missedCalls) implements Identifiable {

    public QueueEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(appointmentId, "appointmentId");
        Objects.requireNonNull(patientId, "patientId");
        Objects.requireNonNull(doctorId, "doctorId");
        Objects.requireNonNull(token, "token");
        Objects.requireNonNull(priority, "priority");
        Objects.requireNonNull(queuedAt, "queuedAt");
        Objects.requireNonNull(status, "status");
        Invariant.atLeast(missedCalls, 0, "Missed calls");
    }

    public QueueEntry withStatus(QueueStatus value) {
        return new QueueEntry(id, appointmentId, patientId, doctorId, token, priority, queuedAt, value, calledAt, missedCalls);
    }

    public QueueEntry withPriority(Priority value) {
        return new QueueEntry(id, appointmentId, patientId, doctorId, token, value, queuedAt, status, calledAt, missedCalls);
    }

    public QueueEntry called(LocalDateTime when) {
        return new QueueEntry(id, appointmentId, patientId, doctorId, token, priority, queuedAt, QueueStatus.CALLED, when, missedCalls);
    }

    /** Patient did not respond: back to waiting, behind everyone of the same priority. */
    public QueueEntry requeued(LocalDateTime when) {
        return new QueueEntry(id, appointmentId, patientId, doctorId, token, priority, when, QueueStatus.WAITING, null, missedCalls + 1);
    }

    public QueueEntry missed() {
        return new QueueEntry(id, appointmentId, patientId, doctorId, token, priority, queuedAt, QueueStatus.MISSED, calledAt, missedCalls + 1);
    }
}
