package com.careflow.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record Consultation(
        String id,
        String appointmentId,
        String patientId,
        String doctorId,
        LocalDateTime startedAt,
        LocalDateTime completedAt,
        String symptoms,
        VitalSigns vitals,
        String diagnosis,
        String notes,
        List<TestRequest> tests,
        String prescriptionId) implements Identifiable {

    public Consultation {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(appointmentId, "appointmentId");
        Objects.requireNonNull(patientId, "patientId");
        Objects.requireNonNull(doctorId, "doctorId");
        Objects.requireNonNull(startedAt, "startedAt");
        symptoms = symptoms == null ? "" : symptoms;
        vitals = vitals == null ? VitalSigns.NONE : vitals;
        diagnosis = diagnosis == null ? "" : diagnosis;
        notes = notes == null ? "" : notes;
        tests = tests == null ? List.of() : List.copyOf(tests);
        prescriptionId = prescriptionId == null ? "" : prescriptionId;
    }

    public boolean isCompleted() {
        return completedAt != null;
    }

    public Consultation withRecord(String newSymptoms, VitalSigns newVitals, String newDiagnosis, String newNotes) {
        return new Consultation(id, appointmentId, patientId, doctorId, startedAt, completedAt,
                newSymptoms, newVitals, newDiagnosis, newNotes, tests, prescriptionId);
    }

    public Consultation withTest(TestRequest test) {
        List<TestRequest> updated = new ArrayList<>(tests);
        updated.add(test);
        return new Consultation(id, appointmentId, patientId, doctorId, startedAt, completedAt,
                symptoms, vitals, diagnosis, notes, updated, prescriptionId);
    }

    public Consultation withPrescription(String newPrescriptionId) {
        return new Consultation(id, appointmentId, patientId, doctorId, startedAt, completedAt,
                symptoms, vitals, diagnosis, notes, tests, newPrescriptionId);
    }

    public Consultation completedAt(LocalDateTime when) {
        return new Consultation(id, appointmentId, patientId, doctorId, startedAt, when,
                symptoms, vitals, diagnosis, notes, tests, prescriptionId);
    }
}
